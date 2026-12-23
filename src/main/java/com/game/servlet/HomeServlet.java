package com.game.servlet;

import com.game.entity.Orders;
import com.game.entity.Playmate;
import com.game.entity.Settlement;
import com.game.entity.User;
import com.game.service.OrderService;
import com.game.service.PlaymateService;
import com.game.service.SettlementService;
import com.game.service.UserService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 首页控制器：按登录角色分发到各自的工作台
 * <ul>
 *     <li>管理员(role=2) -> /admin/dashboard.jsp（管理后台）</li>
 *     <li>陪玩师(role=1) -> /playmate/dashboard.jsp（接单工作台）</li>
 *     <li>普通用户/未登录 -> /index.jsp（玩家商城首页）</li>
 * </ul>
 */
@WebServlet("/home")
public class HomeServlet extends HttpServlet {

    /** 首页推荐位数量 */
    private static final int RECOMMEND_SIZE = 3;

    private PlaymateService playmateService = new PlaymateService();
    private OrderService orderService = new OrderService();
    private SettlementService settlementService = new SettlementService();
    private UserService userService = new UserService();
    private com.game.service.ReviewService reviewService = new com.game.service.ReviewService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession();
        User loginUser = (User) session.getAttribute("loginUser");

        // 管理员 -> 管理后台
        if (loginUser != null && loginUser.getRole() == 2) {
            try {
                loadAdminDashboard(req, loginUser);
            } catch (Exception e) {
                req.setAttribute("msg", "数据加载失败：" + e.getMessage());
            }
            req.getRequestDispatcher("/admin/dashboard.jsp").forward(req, resp);
            return;
        }

        // 陪玩师 -> 接单工作台
        if (loginUser != null && loginUser.getRole() == 1) {
            try {
                loadPlaymateDashboard(req, loginUser);
            } catch (Exception e) {
                req.setAttribute("msg", "数据加载失败：" + e.getMessage());
            }
            req.getRequestDispatcher("/playmate/dashboard.jsp").forward(req, resp);
            return;
        }

        // 普通用户 / 未登录 -> 商城首页
        try {
            loadCustomerHome(req);
        } catch (Exception e) {
            req.setAttribute("msg", "数据加载失败：" + e.getMessage());
        }
        req.getRequestDispatcher("/index.jsp").forward(req, resp);
    }

    /** 玩家商城首页：评分最高的陪玩师 */
    private void loadCustomerHome(HttpServletRequest req) throws Exception {
        List<Playmate> all = playmateService.listApproved();
        all.sort(Comparator.comparing(Playmate::getAvgScore,
                Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder())));
        List<Playmate> recommend = new ArrayList<>();
        for (Playmate p : all) {
            if (recommend.size() >= RECOMMEND_SIZE) {
                break;
            }
            recommend.add(p);
        }
        req.setAttribute("recommendList", recommend);
        req.setAttribute("playmateCount", all.size());
        // 卡片上的接单数与平台好评率都取自数据库统计，不用展示用的示意值
        req.setAttribute("orderCountMap", orderService.countByPlaymate());
        req.setAttribute("goodRate", reviewService.platformGoodRate());
    }

    /** 管理员后台：平台整体统计 + 待审核列表 + 最近订单 */
    private void loadAdminDashboard(HttpServletRequest req, User admin) throws Exception {
        int userCount = userService.count();
        List<Playmate> approved = playmateService.listByStatus(1);
        List<Playmate> pending = playmateService.listByStatus(0);
        List<Orders> orders = orderService.listForUser(admin, null);
        List<Settlement> settlements = settlementService.listAll();

        BigDecimal totalTrade = BigDecimal.ZERO;
        BigDecimal platformIncome = BigDecimal.ZERO;
        for (Orders o : orders) {
            if (o.getTotalMoney() != null && o.getStatus() != 5) {
                totalTrade = totalTrade.add(o.getTotalMoney());
            }
        }
        for (Settlement s : settlements) {
            if (s.getTotalMoney() != null && s.getPlaymateIncome() != null) {
                platformIncome = platformIncome.add(s.getTotalMoney().subtract(s.getPlaymateIncome()));
            }
        }

        req.setAttribute("userCount", userCount);
        req.setAttribute("playmateCount", approved.size());
        req.setAttribute("pendingCount", pending.size());
        req.setAttribute("orderCount", orders.size());
        req.setAttribute("totalTrade", totalTrade);
        req.setAttribute("platformIncome", platformIncome);
        req.setAttribute("pendingPlaymates", pending);
        req.setAttribute("recentOrders", orders.size() > 6 ? orders.subList(0, 6) : orders);
    }

    /** 陪玩师工作台：我的资料 + 我的订单统计 + 待处理订单 */
    private void loadPlaymateDashboard(HttpServletRequest req, User playmateUser) throws Exception {
        Playmate profile = playmateService.findByUserId(playmateUser.getId());
        List<Orders> orders = orderService.listForUser(playmateUser, null);

        int waitAccept = 0;   // 待接单
        int inService = 0;    // 进行中(已接单/服务中)
        int finished = 0;     // 已完成/待评价
        BigDecimal income = BigDecimal.ZERO;
        for (Orders o : orders) {
            if (o.getStatus() == 0) {
                waitAccept++;
            } else if (o.getStatus() == 1 || o.getStatus() == 2) {
                inService++;
            } else if (o.getStatus() == 3 || o.getStatus() == 4) {
                finished++;
                if (o.getTotalMoney() != null) {
                    // 平台抽成 20%，陪玩师实得 80%
                    income = income.add(o.getTotalMoney().multiply(new BigDecimal("0.8")));
                }
            }
        }

        req.setAttribute("myProfile", profile);
        req.setAttribute("orderCount", orders.size());
        req.setAttribute("waitAccept", waitAccept);
        req.setAttribute("inService", inService);
        req.setAttribute("finished", finished);
        req.setAttribute("income", income);
        req.setAttribute("myOrders", orders.size() > 6 ? orders.subList(0, 6) : orders);
    }
}
