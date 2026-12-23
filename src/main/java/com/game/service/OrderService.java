package com.game.service;

import com.game.dao.OrderDao;
import com.game.dao.PlaymateDao;
import com.game.entity.Orders;
import com.game.entity.Playmate;
import com.game.entity.User;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.SQLIntegrityConstraintViolationException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 订单业务层：下单、接单、开始、完成、取消，以及订单状态流转控制
 *
 * <p>状态流转：</p>
 * <pre>
 * 0待接单 --陪玩师接单--> 1已接单 --陪玩师开始--> 2进行中
 *         --陪玩师完成--> 3待评价 --用户评价后(ReviewService)--> 4已完成
 * 0/1 状态可由下单用户取消 --> 5已取消
 * </pre>
 * <p>所有状态迁移都在本层判断"当前状态是否允许该操作"，控制器只负责取参与转发，
 * 避免把业务规则散落到 JSP 与 Servlet 里（分层职责见架构文档 ADR-001）。</p>
 */
public class OrderService {

    /** 备注最大长度，与 orders.remark VARCHAR(255) 对齐并留出安全余量 */
    private static final int REMARK_MAX = 120;
    /** 同一用户对同一陪玩师的下单间隔（秒），用于拦截重复提交 */
    private static final int DUPLICATE_WINDOW_SECONDS = 60;
    /** 订单号冲突重试次数 */
    private static final int ORDER_NO_RETRY = 3;
    /** 预约时间最远可提前 30 天 */
    private static final long APPOINT_MAX_AHEAD_MS = 30L * 24 * 3600 * 1000;

    private static final SecureRandom RANDOM = new SecureRandom();

    private OrderDao orderDao = new OrderDao();
    private PlaymateDao playmateDao = new PlaymateDao();

    /**
     * 用户创建订单
     */
    public void create(User loginUser, int playmateId, String appointTimeStr,
                       String hoursStr, String remark) throws Exception {
        if (loginUser == null) {
            throw new IllegalArgumentException("登录状态已失效，请重新登录");
        }
        // ---------- 基础校验 ----------
        Playmate playmate = playmateDao.findById(playmateId);
        if (playmate == null) {
            throw new IllegalArgumentException("陪玩师不存在");
        }
        if (playmate.getStatus() != 1) {
            throw new IllegalArgumentException("该陪玩师未通过审核，无法下单");
        }
        if (playmate.getUserId().equals(loginUser.getId())) {
            throw new IllegalArgumentException("不能给自己下单");
        }
        Date appointTime;
        try {
            appointTime = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm").parse(appointTimeStr);
        } catch (Exception e) {
            throw new IllegalArgumentException("预约时间格式不正确");
        }
        if (appointTime.before(new Date())) {
            throw new IllegalArgumentException("预约时间不能早于当前时间");
        }
        // 预约时间不超过 30 天，防止误填导致订单长期挂起
        if (appointTime.getTime() - System.currentTimeMillis() > APPOINT_MAX_AHEAD_MS) {
            throw new IllegalArgumentException("预约时间不能超过 30 天以后");
        }
        int hours;
        try {
            hours = Integer.parseInt(hoursStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("陪玩时长必须是整数");
        }
        if (hours < 1 || hours > 12) {
            throw new IllegalArgumentException("陪玩时长需在 1~12 小时之间");
        }
        if (remark != null) {
            remark = remark.trim();
            if (remark.length() > REMARK_MAX) {
                throw new IllegalArgumentException("备注不能超过 " + REMARK_MAX + " 个字");
            }
        }
        // ---------- 幂等校验：60 秒内重复下单视为误触 ----------
        if (orderDao.countRecent(loginUser.getId(), playmateId, DUPLICATE_WINDOW_SECONDS) > 0) {
            throw new IllegalArgumentException("您刚刚已提交过该陪玩师的订单，请勿重复提交");
        }
        // ---------- 计算总金额：单价 x 时长 ----------
        BigDecimal totalMoney = playmate.getPrice().multiply(new BigDecimal(hours));
        // ---------- 构造订单并入库（订单号冲突时重试） ----------
        Orders order = new Orders();
        order.setUserId(loginUser.getId());
        order.setPlaymateId(playmateId);
        order.setAppointTime(appointTime);
        order.setHours(hours);
        order.setTotalMoney(totalMoney);
        order.setRemark(remark);
        order.setStatus(0); // 待接单

        SQLIntegrityConstraintViolationException last = null;
        for (int attempt = 0; attempt < ORDER_NO_RETRY; attempt++) {
            order.setOrderNo(generateOrderNo());
            try {
                orderDao.insert(order);
                return;
            } catch (SQLIntegrityConstraintViolationException e) {
                // 唯一键冲突：极大概率是订单号撞车，换号重试；其他约束冲突继续抛出
                last = e;
                if (!isDuplicateOrderNo(e)) {
                    throw e;
                }
            }
        }
        throw new IllegalStateException("订单号生成冲突，请稍后重试", last);
    }

    /**
     * 陪玩师接单：0待接单 -> 1已接单
     */
    public void accept(User loginUser, int orderId) throws Exception {
        Orders order = checkAndGet(loginUser, orderId);
        if (order.getStatus() != 0) {
            throw new IllegalArgumentException("当前订单状态不可接单");
        }
        orderDao.updateStatus(orderId, 1);
    }

    /**
     * 陪玩师开始服务：1已接单 -> 2进行中
     */
    public void start(User loginUser, int orderId) throws Exception {
        Orders order = checkAndGet(loginUser, orderId);
        if (order.getStatus() != 1) {
            throw new IllegalArgumentException("当前订单状态不可开始服务");
        }
        orderDao.updateStatus(orderId, 2);
    }

    /**
     * 陪玩师完成服务：2进行中 -> 3待评价，并记录完成时间
     */
    public void finish(User loginUser, int orderId) throws Exception {
        Orders order = checkAndGet(loginUser, orderId);
        if (order.getStatus() != 2) {
            throw new IllegalArgumentException("当前订单状态不可完成服务");
        }
        orderDao.finish(orderId);
    }

    /**
     * 取消订单：0待接单/1已接单 状态下，下单用户可取消 -> 5已取消
     */
    public void cancel(User loginUser, int orderId) throws Exception {
        Orders order = orderDao.findById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        // 只有下单用户本人可以取消
        if (!order.getUserId().equals(loginUser.getId())) {
            throw new IllegalArgumentException("只有下单用户本人才能取消订单");
        }
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            throw new IllegalArgumentException("订单已开始服务，无法取消");
        }
        orderDao.updateStatus(orderId, 5);
    }

    /**
     * 按登录用户角色查询订单列表：
     * 普通用户 -> 我下单的；陪玩师 -> 我接的单；管理员 -> 全部订单
     *
     * @param status 状态筛选，null 表示全部
     */
    public List<Orders> listForUser(User loginUser, Integer status) throws Exception {
        if (loginUser.getRole() == 2) {
            return orderDao.listAll(status);
        }
        if (loginUser.getRole() == 1) {
            return orderDao.listByPlaymateUserId(loginUser.getId(), status);
        }
        return orderDao.listByUserId(loginUser.getId(), status);
    }

    /** 根据主键查询订单（详情/评价页用） */
    public Orders findById(int orderId) throws Exception {
        return orderDao.findById(orderId);
    }

    /** 每位陪玩师的有效接单数（首页卡片、资料主页展示用） */
    public Map<Integer, Integer> countByPlaymate() throws Exception {
        return orderDao.countByPlaymate();
    }

    /**
     * 校验订单存在且属于当前陪玩师，返回订单对象
     */
    private Orders checkAndGet(User loginUser, int orderId) throws Exception {
        Orders order = orderDao.findById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        Playmate playmate = playmateDao.findById(order.getPlaymateId());
        if (playmate == null || !playmate.getUserId().equals(loginUser.getId())) {
            throw new IllegalArgumentException("无权操作他人订单");
        }
        return order;
    }

    /**
     * 生成订单号：GP + 时间戳（秒） + 6 位密码学随机数
     *
     * <p>原实现用 {@code new Random()} 取 3 位，同一秒内并发或连续下单撞号概率不可忽略；
     * 现在随机位扩到 6 位并用 SecureRandom，配合库上的唯一约束与上层重试兜底。</p>
     */
    private String generateOrderNo() {
        return "GP" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())
                + String.format("%06d", RANDOM.nextInt(1000000));
    }

    /** 判断唯一键冲突是否发生在 order_no 上 */
    private boolean isDuplicateOrderNo(SQLIntegrityConstraintViolationException e) {
        String msg = e.getMessage();
        return msg != null && msg.toLowerCase().contains("order_no");
    }
}
