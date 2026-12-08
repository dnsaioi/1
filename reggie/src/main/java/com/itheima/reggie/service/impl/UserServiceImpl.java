package com.itheima.reggie.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.reggie.common.CustomException;
import com.itheima.reggie.common.ResultCode;
import com.itheima.reggie.entity.User;
import com.itheima.reggie.mapper.UserMapper;
import com.itheima.reggie.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户端登录业务（练习 1：随机验证码）
 *
 * 教材第 11 章的用户端短信登录，这里按练习要求改成：
 *   1. 验证码用 Random 生成 6 位随机数，不再固定 123456
 *   2. 不再把验证码返回给前端，打印到控制台代替短信
 *   3. 验证码按手机号暂存，5 分钟有效，校验通过后作废
 *
 * 注意：项目 source 级别是 Java 11，所以这里用静态内部类而不是 record。
 */
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    /** 验证码有效期：5 分钟（毫秒） */
    private static final long CODE_TTL_MS = 5 * 60 * 1000L;

    /** 演示环境用内存暂存验证码：手机号 → (验证码, 过期时间) */
    private final ConcurrentHashMap<String, SmsCode> smsCodes = new ConcurrentHashMap<>();

    /** 一条验证码记录 */
    private static class SmsCode {
        private final String code;
        private final long expireAt;

        private SmsCode(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }

    @Override
    public void sendCode(String phone) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new CustomException(ResultCode.PARAM_ERROR, "手机号格式不正确");
        }

        // ★ 练习 1：%06d 保证不足 6 位时前面补 0
        String code = String.format("%06d", new Random().nextInt(1000000));

        // 按手机号暂存，登录时要用同一个码校验
        smsCodes.put(phone, new SmsCode(code, System.currentTimeMillis() + CODE_TTL_MS));

        // 打印到控制台代替发短信 —— 从控制台读取验证码填到登录页
        log.info("【演示短信】手机号 {} 的验证码是：{}（{} 分钟内有效）", phone, code, CODE_TTL_MS / 60000);

        // 同时写到项目根目录的 verification-code.txt，方便不看控制台的同学查看
        try {
            Path file = Paths.get(System.getProperty("user.dir"), "verification-code.txt");
            String text = "手机号：" + phone + System.lineSeparator()
                    + "验证码：" + code + System.lineSeparator()
                    + "生成时间：" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    + "（5 分钟内有效）" + System.lineSeparator();
            Files.write(file, text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            log.warn("写验证码文件失败，请查看控制台日志：{}", ex.getMessage());
        }
    }

    @Override
    public User login(String phone, String code) {
        // ① 校验验证码：按手机号取暂存的码，检查是否过期、是否一致
        SmsCode smsCode = smsCodes.get(phone);
        if (smsCode == null || smsCode.expireAt < System.currentTimeMillis()) {
            smsCodes.remove(phone);
            throw new CustomException(ResultCode.CREDENTIAL_ERROR, "验证码已过期，请重新发送");
        }
        if (!smsCode.code.equals(code)) {
            throw new CustomException(ResultCode.CREDENTIAL_ERROR, "验证码不正确");
        }
        // 校验通过立刻作废，防止同一个码反复登录
        smsCodes.remove(phone);

        // ② 按手机号查人，查不到就是新用户，就地注册
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, phone);
        User user = getOne(queryWrapper);
        if (user == null) {
            user = new User();
            user.setPhone(phone);
            // 昵称自动生成：瑞吉用户 + 手机后四位
            user.setName("瑞吉用户" + phone.substring(7));
            user.setStatus(1);
            save(user);
        }
        return user;
    }
}
