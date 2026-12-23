package com.game.dao;

import com.game.entity.Review;
import com.game.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 评价数据访问层（原生 JDBC）
 */
public class ReviewDao {

    /** 新增评价 */
    public void insert(Review r) throws SQLException {
        String sql = "INSERT INTO review (order_id, user_id, playmate_id, score, content, create_time) " +
                "VALUES (?, ?, ?, ?, ?, NOW())";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, r.getOrderId());
            ps.setInt(2, r.getUserId());
            ps.setInt(3, r.getPlaymateId());
            ps.setInt(4, r.getScore());
            ps.setString(5, r.getContent());
            ps.executeUpdate();
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 查询某陪玩师收到的评价（联表取评价用户昵称，按时间倒序） */
    public List<Review> listByPlaymateId(int playmateId) throws SQLException {
        String sql = "SELECT r.*, u.nickname AS user_nickname FROM review r " +
                "JOIN user u ON r.user_id = u.id WHERE r.playmate_id = ? ORDER BY r.create_time DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Review> list = new ArrayList<Review>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, playmateId);
            rs = ps.executeQuery();
            while (rs.next()) {
                Review r = new Review();
                r.setId(rs.getInt("id"));
                r.setOrderId(rs.getInt("order_id"));
                r.setUserId(rs.getInt("user_id"));
                r.setPlaymateId(rs.getInt("playmate_id"));
                r.setScore(rs.getInt("score"));
                r.setContent(rs.getString("content"));
                r.setCreateTime(rs.getTimestamp("create_time"));
                r.setUserNickname(rs.getString("user_nickname"));
                list.add(r);
            }
            return list;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 判断某订单是否已评价过（防止重复评价） */
    public boolean existsByOrderId(int orderId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM review WHERE order_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, orderId);
            rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 查询某订单的评价（订单列表展示星级与评价内容） */
    public Review findByOrderId(int orderId) throws SQLException {
        String sql = "SELECT * FROM review WHERE order_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, orderId);
            rs = ps.executeQuery();
            return rs.next() ? mapRow(rs) : null;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 平台好评统计：总评价数与 4 星及以上评价数
     *
     * @return int[0]=评价总数，int[1]=4 星及以上数量
     */
    public int[] platformScoreStats() throws SQLException {
        String sql = "SELECT COUNT(*), SUM(CASE WHEN score >= 4 THEN 1 ELSE 0 END) FROM review";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                return new int[]{rs.getInt(1), rs.getInt(2)};
            }
            return new int[]{0, 0};
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    // ==================== 以下为重载：由上层传入连接，参与同一事务 ====================

    /**
     * 新增评价（事务内版本）
     *
     * <p>不在此处关闭连接，由调用方统一提交或回滚，保证"写评价 + 改订单状态 +
     * 刷新平均分 + 生成结算"四步同生共死。</p>
     */
    public void insert(Connection conn, Review r) throws SQLException {
        String sql = "INSERT INTO review (order_id, user_id, playmate_id, score, content, create_time) " +
                "VALUES (?, ?, ?, ?, ?, NOW())";
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, r.getOrderId());
            ps.setInt(2, r.getUserId());
            ps.setInt(3, r.getPlaymateId());
            ps.setInt(4, r.getScore());
            ps.setString(5, r.getContent());
            ps.executeUpdate();
        } finally {
            closeQuietly(ps);
        }
    }

    /** 订单是否已评价（事务内版本） */
    public boolean existsByOrderId(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM review WHERE order_id = ?";
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, orderId);
            rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } finally {
            closeQuietly(rs);
            closeQuietly(ps);
        }
    }

    private void closeQuietly(AutoCloseable c) {
        if (c != null) {
            try {
                c.close();
            } catch (Exception ignored) {
            }
        }
    }

    /** 结果集 -> 实体映射 */
    private Review mapRow(ResultSet rs) throws SQLException {
        Review r = new Review();
        r.setId(rs.getInt("id"));
        r.setOrderId(rs.getInt("order_id"));
        r.setUserId(rs.getInt("user_id"));
        r.setPlaymateId(rs.getInt("playmate_id"));
        r.setScore(rs.getInt("score"));
        r.setContent(rs.getString("content"));
        r.setCreateTime(rs.getTimestamp("create_time"));
        return r;
    }
}
