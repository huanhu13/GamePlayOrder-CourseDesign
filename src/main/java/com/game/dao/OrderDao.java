package com.game.dao;

import com.game.entity.Orders;
import com.game.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单数据访问层（原生 JDBC）
 */
public class OrderDao {

    /**
     * 统计每位陪玩师的有效接单数（已接单、进行中、待评价、已完成计入，待接单与已取消不计）
     *
     * @return 陪玩师 id -> 接单数
     */
    public Map<Integer, Integer> countByPlaymate() throws SQLException {
        String sql = "SELECT playmate_id, COUNT(*) AS cnt FROM orders "
                + "WHERE status IN (1, 2, 3, 4) GROUP BY playmate_id";
        Map<Integer, Integer> map = new HashMap<Integer, Integer>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                map.put(rs.getInt("playmate_id"), rs.getInt("cnt"));
            }
            return map;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 查询字段（联表获取用户昵称、陪玩师信息） */
    private static final String BASE_SELECT =
            "SELECT o.*, u.nickname AS user_nickname, pu.nickname AS playmate_nickname, " +
            "p.game_name, p.price " +
            "FROM orders o " +
            "JOIN user u ON o.user_id = u.id " +
            "JOIN playmate p ON o.playmate_id = p.id " +
            "JOIN user pu ON p.user_id = pu.id ";

    /** 新增订单 */
    public void insert(Orders o) throws SQLException {
        String sql = "INSERT INTO orders (order_no, user_id, playmate_id, order_time, appoint_time, " +
                "hours, total_money, remark, status) VALUES (?, ?, ?, NOW(), ?, ?, ?, ?, 0)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, o.getOrderNo());
            ps.setInt(2, o.getUserId());
            ps.setInt(3, o.getPlaymateId());
            ps.setTimestamp(4, new java.sql.Timestamp(o.getAppointTime().getTime()));
            ps.setInt(5, o.getHours());
            ps.setBigDecimal(6, o.getTotalMoney());
            ps.setString(7, o.getRemark());
            ps.executeUpdate();
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 根据主键查询 */
    public Orders findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE o.id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            return rs.next() ? mapRow(rs) : null;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 查询某用户的所有订单（按下单时间倒序），status 传 null 不筛状态 */
    public List<Orders> listByUserId(int userId, Integer status) throws SQLException {
        String sql = BASE_SELECT + "WHERE o.user_id = ?" + statusClause(status) + " ORDER BY o.order_time DESC";
        return queryList(sql, userId, status);
    }

    /** 查询某陪玩师（按关联用户 id）接到的所有订单，status 传 null 不筛状态 */
    public List<Orders> listByPlaymateUserId(int playmateUserId, Integer status) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.user_id = ?" + statusClause(status) + " ORDER BY o.order_time DESC";
        return queryList(sql, playmateUserId, status);
    }

    /** 查询全部订单（管理员用），status 传 null 不筛状态 */
    public List<Orders> listAll(Integer status) throws SQLException {
        String where = status == null ? "" : "WHERE o.status = ? ";
        String sql = BASE_SELECT + where + "ORDER BY o.order_time DESC";
        return queryList(sql, null, status);
    }

    /**
     * 状态筛选片段
     *
     * <p>状态取值来自业务枚举（0~5），仍走占位符而不是拼字面量，
     * 保证"状态筛选"和"游戏名筛选"使用同一套参数绑定方式，不引入拼接口子。</p>
     */
    private String statusClause(Integer status) {
        return status == null ? "" : " AND o.status = ?";
    }

    /** 更新订单状态（不含完成时间） */
    public void updateStatus(int id, int status) throws SQLException {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 陪玩师完成服务：状态改为待评价(3)并记录完成时间 */
    public void finish(int id) throws SQLException {
        String sql = "UPDATE orders SET status = 3, finish_time = NOW() WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            ps.executeUpdate();
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 更新订单状态（事务内版本，连接由调用方持有） */
    public void updateStatus(Connection conn, int id, int status) throws SQLException {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } finally {
            if (ps != null) {
                try {
                    ps.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * 统计某用户在 N 秒内对同一陪玩师提交的、尚未完成的订单数
     *
     * <p>用于拦截"连点两次下单"造成的重复订单：真实场景里前端重复提交、
     * 用户回退再提交都会命中这条规则。</p>
     */
    public int countRecent(int userId, int playmateId, int seconds) throws SQLException {
        String sql = "SELECT COUNT(*) FROM orders WHERE user_id = ? AND playmate_id = ? " +
                "AND status IN (0, 1, 2, 3) AND order_time > DATE_SUB(NOW(), INTERVAL ? SECOND)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, userId);
            ps.setInt(2, playmateId);
            ps.setInt(3, seconds);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 通用列表查询：第一个参数可为 null（管理员查全部），第二个参数为状态筛选 */
    private List<Orders> queryList(String sql, Integer ownerParam, Integer status) throws SQLException {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Orders> list = new ArrayList<Orders>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            int idx = 1;
            if (ownerParam != null) {
                ps.setInt(idx++, ownerParam);
            }
            if (status != null) {
                ps.setInt(idx, status);
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 结果集 -> 实体映射 */
    private Orders mapRow(ResultSet rs) throws SQLException {
        Orders o = new Orders();
        o.setId(rs.getInt("id"));
        o.setOrderNo(rs.getString("order_no"));
        o.setUserId(rs.getInt("user_id"));
        o.setPlaymateId(rs.getInt("playmate_id"));
        o.setOrderTime(rs.getTimestamp("order_time"));
        o.setAppointTime(rs.getTimestamp("appoint_time"));
        o.setHours(rs.getInt("hours"));
        o.setTotalMoney(rs.getBigDecimal("total_money"));
        o.setRemark(rs.getString("remark"));
        o.setStatus(rs.getInt("status"));
        o.setFinishTime(rs.getTimestamp("finish_time"));
        o.setUserNickname(rs.getString("user_nickname"));
        o.setPlaymateNickname(rs.getString("playmate_nickname"));
        o.setGameName(rs.getString("game_name"));
        o.setPrice(rs.getBigDecimal("price"));
        return o;
    }
}
