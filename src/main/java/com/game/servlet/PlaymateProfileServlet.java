package com.game.servlet;

import com.game.entity.Playmate;
import com.game.entity.Review;
import com.game.entity.User;
import com.game.service.OrderService;
import com.game.service.PlaymateService;
import com.game.service.ReviewService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

/**
 * 陪玩师个人资料主页：展示资料卡、服务数据、真实评价，支持本人在线编辑
 * GET /playmate/profile        查看自己的资料
 * GET /playmate/profile?id=x   查看指定陪玩师资料（大厅/推荐点击进入）
 * POST /playmate/profile       保存本人资料修改
 */
@WebServlet("/playmate/profile")
public class PlaymateProfileServlet extends HttpServlet {

    private PlaymateService playmateService = new PlaymateService();
    private ReviewService reviewService = new ReviewService();
    private OrderService orderService = new OrderService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession();
        User loginUser = (User) session.getAttribute("loginUser");
        String idParam = req.getParameter("id");

        try {
            Playmate profile;
            boolean isOwner;
            if (idParam != null && !idParam.trim().isEmpty()) {
                int id = Integer.parseInt(idParam);
                profile = playmateService.findById(id);
                isOwner = profile != null && loginUser != null
                        && profile.getUserId().equals(loginUser.getId());
            } else {
                profile = playmateService.findByUserId(loginUser.getId());
                isOwner = true;
            }

            if (profile == null) {
                session.setAttribute("msg", "您还没有陪玩师资料，请先提交入驻申请");
                resp.sendRedirect(req.getContextPath() + "/playmate/apply");
                return;
            }

            // 补齐昵称（findById/findByUserId 未联表）
            if (profile.getNickname() == null) {
                User owner = new com.game.dao.UserDao().findById(profile.getUserId());
                if (owner != null) {
                    profile.setNickname(owner.getNickname());
                }
            }

            List<Review> reviews = reviewService.listByPlaymateId(profile.getId());
            Integer accepted = orderService.countByPlaymate().get(profile.getId());
            req.setAttribute("profile", profile);
            req.setAttribute("isOwner", isOwner);
            req.setAttribute("reviews", reviews);
            req.setAttribute("orderCount", accepted == null ? 0 : accepted);
            req.setAttribute("goodRate", reviews.isEmpty() ? "100" : calcGoodRate(reviews));
        } catch (Exception e) {
            req.setAttribute("msg", "资料加载失败：" + e.getMessage());
            session.setAttribute("msg", "资料加载失败：" + e.getMessage());
            resp.sendRedirect(req.getContextPath() + "/home");
            return;
        }

        req.getRequestDispatcher("/playmate/profile.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession();
        User loginUser = (User) session.getAttribute("loginUser");
        String gameName = req.getParameter("gameName");
        String area = req.getParameter("area");
        String price = req.getParameter("price");
        String intro = req.getParameter("intro");
        try {
            playmateService.updateProfile(loginUser, gameName, area, price, intro);
            session.setAttribute("msg", "个人资料已更新");
        } catch (Exception e) {
            session.setAttribute("msg", e.getMessage());
        }
        resp.sendRedirect(req.getContextPath() + "/playmate/profile");
    }

    /** 好评率：4 星及以上占比 */
    private String calcGoodRate(List<Review> reviews) {
        int good = 0;
        for (Review r : reviews) {
            if (r.getScore() != null && r.getScore() >= 4) {
                good++;
            }
        }
        return String.format("%.0f", good * 100.0 / reviews.size());
    }
}
