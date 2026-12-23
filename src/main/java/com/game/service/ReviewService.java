package com.game.service;

import com.game.dao.OrderDao;
import com.game.dao.PlaymateDao;
import com.game.dao.ReviewDao;
import com.game.dao.SettlementDao;
import com.game.entity.Orders;
import com.game.entity.Review;
import com.game.entity.Settlement;
import com.game.entity.User;
import com.game.util.DBUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 评价业务层：用户评价 + 完成订单 + 生成结算 + 刷新陪玩师评分
 *
 * <p>四步写操作放在同一事务里：任一步失败全部回滚。
 * 原实现每步各取一个连接、各自自动提交，如果"写评价成功、生成结算失败"，
 * 订单已变已完成却没有结算记录，管理员按结算表对账就会漏掉这笔钱，
 * 属于典型的脏数据。现在用一个连接 + 手动提交解决（ADR-005）。</p>
 */
public class ReviewService {

    /** 平台抽成比例（20%），可按需调整 */
    private static final BigDecimal PLATFORM_RATE = new BigDecimal("0.20");
    /** 评价内容最大长度 */
    private static final int CONTENT_MAX = 200;

    private ReviewDao reviewDao = new ReviewDao();
    private OrderDao orderDao = new OrderDao();
    private PlaymateDao playmateDao = new PlaymateDao();
    private SettlementDao settlementDao = new SettlementDao();

    /**
     * 用户提交评价：事务内完成
     * 1. 保存评价记录
     * 2. 订单状态 -> 4已完成
     * 3. 刷新陪玩师平均评分
     * 4. 生成结算记录
     *
     * <p>校验全部前置到事务外，用完即关闭连接，避免校验失败也占着事务。</p>
     */
    public void submit(User loginUser, int orderId, int score, String content) throws Exception {
        // ---------- 订单校验 ----------
        Orders order = orderDao.findById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getUserId().equals(loginUser.getId())) {
            throw new IllegalArgumentException("只有下单用户本人才能评价");
        }
        if (order.getStatus() != 3) {
            throw new IllegalArgumentException("当前订单状态不可评价");
        }
        // ---------- 评分与内容校验 ----------
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("评分必须是 1~5 的整数");
        }
        if (content != null && content.trim().length() > CONTENT_MAX) {
            throw new IllegalArgumentException("评价内容不能超过 " + CONTENT_MAX + " 个字");
        }
        if (reviewDao.existsByOrderId(orderId)) {
            throw new IllegalArgumentException("该订单已评价过，请勿重复评价");
        }
        // ---------- 事务：评价 + 订单 + 评分 + 结算 ----------
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

            Review review = new Review();
            review.setOrderId(orderId);
            review.setUserId(loginUser.getId());
            review.setPlaymateId(order.getPlaymateId());
            review.setScore(score);
            review.setContent(content == null ? null : content.trim());
            reviewDao.insert(conn, review);

            orderDao.updateStatus(conn, orderId, 4);
            playmateDao.refreshAvgScore(conn, order.getPlaymateId());

            // 收入 = 总金额 x (1 - 平台抽成)，保留两位小数四舍五入
            Settlement settlement = new Settlement();
            settlement.setOrderId(orderId);
            settlement.setTotalMoney(order.getTotalMoney());
            settlement.setPlatformRate(PLATFORM_RATE);
            settlement.setPlaymateIncome(order.getTotalMoney()
                    .multiply(BigDecimal.ONE.subtract(PLATFORM_RATE))
                    .setScale(2, RoundingMode.HALF_UP));
            settlementDao.insert(conn, settlement);

            conn.commit();
        } catch (SQLException e) {
            rollback(conn);
            throw e;
        } catch (RuntimeException e) {
            rollback(conn);
            throw e;
        } finally {
            // 恢复自动提交再归还连接，避免影响连接复用
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
                try {
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /** 查询某陪玩师收到的评价（陪玩师个人资料页展示用） */
    public List<Review> listByPlaymateId(int playmateId) throws Exception {
        return reviewDao.listByPlaymateId(playmateId);
    }

    /** 平台好评率（4 星及以上占比），无评价时返回 100 */
    public String platformGoodRate() throws Exception {
        int[] stats = reviewDao.platformScoreStats();
        if (stats[0] == 0) {
            return "100";
        }
        return String.format("%.0f", stats[1] * 100.0 / stats[0]);
    }

    /** 回滚并忽略回滚自身的异常，保证原始异常能向上抛 */
    private void rollback(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }
}
