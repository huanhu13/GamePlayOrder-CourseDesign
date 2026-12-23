package com.game.service;

import com.game.dao.UserDao;
import com.game.entity.User;
import com.game.util.PasswordUtil;

/**
 * 用户业务层：注册、登录
 */
public class UserService {

    /** 昵称最大长度，与 user.nickname VARCHAR(50) 的中文占用保持一致 */
    private static final int NICKNAME_MAX = 20;

    private UserDao userDao = new UserDao();

    /**
     * 用户注册
     *
     * @return 注册成功后的用户对象
     */
    public User register(String username, String password, String confirmPassword,
                         String nickname, String phone) throws Exception {
        // ---------- 基础校验 ----------
        if (isEmpty(username)) {
            throw new IllegalArgumentException("登录名不能为空");
        }
        username = username.trim();
        if (username.length() < 3 || username.length() > 20) {
            throw new IllegalArgumentException("登录名长度需在 3~20 位之间");
        }
        if (!username.matches("^[A-Za-z0-9_]+$")) {
            throw new IllegalArgumentException("登录名只能包含字母、数字与下划线");
        }
        if (isEmpty(password) || password.length() < 6) {
            throw new IllegalArgumentException("密码不能为空且至少 6 位");
        }
        if (password.length() > 32) {
            throw new IllegalArgumentException("密码长度不能超过 32 位");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }
        if (isEmpty(nickname)) {
            throw new IllegalArgumentException("昵称不能为空");
        }
        nickname = nickname.trim();
        if (nickname.length() > NICKNAME_MAX) {
            throw new IllegalArgumentException("昵称不能超过 " + NICKNAME_MAX + " 个字符");
        }
        if (!isEmpty(phone)) {
            phone = phone.trim();
            if (!phone.matches("^1[3-9]\\d{9}$")) {
                throw new IllegalArgumentException("手机号格式不正确");
            }
        }
        // ---------- 业务校验：登录名唯一 ----------
        if (userDao.findByUsername(username) != null) {
            throw new IllegalArgumentException("该登录名已被注册");
        }
        // ---------- 构造实体并入库 ----------
        User user = new User();
        user.setUsername(username);
        user.setPassword(PasswordUtil.hash(password)); // 加盐迭代摘要，不落明文也不落裸 MD5
        user.setNickname(nickname);
        user.setPhone(isEmpty(phone) ? null : phone);
        user.setRole(0); // 默认普通用户
        userDao.insert(user);
        return user;
    }

    /**
     * 用户登录
     *
     * <p>存量账号的口令还是历史 MD5 格式，校验通过后立即用 PBKDF2 重写，
     * 用户无感知，库里的弱摘要会在一次登录内被替换掉。
     * 用户不存在与口令错误统一提示，避免被用来探测账号是否注册。</p>
     *
     * @return 登录成功的用户对象
     */
    public User login(String username, String password) throws Exception {
        if (isEmpty(username) || isEmpty(password)) {
            throw new IllegalArgumentException("登录名和密码不能为空");
        }
        User user = userDao.findByUsername(username.trim());
        if (user == null || !PasswordUtil.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("登录名或密码错误");
        }
        if (!PasswordUtil.isPbkdf2(user.getPassword())) {
            userDao.updatePassword(user.getId(), PasswordUtil.hash(password));
        }
        return user;
    }

    /** 注册用户总数（工作台与后台统计用） */
    public int count() throws Exception {
        return userDao.count();
    }

    /** 判断字符串是否为空 */
    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }
}
