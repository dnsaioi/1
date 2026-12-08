package com.shiguang.takeout.service;

import com.shiguang.takeout.common.BusinessException;
import com.shiguang.takeout.common.JwtUtil;
import com.shiguang.takeout.dto.UserLoginDTO;
import com.shiguang.takeout.entity.User;
import com.shiguang.takeout.mapper.UserMapper;
import com.shiguang.takeout.vo.UserLoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户端登录：手机号 + 短信验证码
 *
 * 这个类是全篇最值得看的一段代码：注册和登录被合并成了同一个方法。
 *
 * 为什么可以合并？
 *   手机号 + 验证码的方式里，「能不能证明这个手机号是你的」这一步，
 *   登录和注册是完全一样的。既然已经验证过了，就没必要再让用户填一次表单。
 *
 * 流程：
 *   验证码对不对 → 按手机号查人 → 查不到就插入 → 签发令牌
 *
 * ★ 练习 1 已完成：验证码改成真的随机，且不再返回给前端（打印到控制台代替短信）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserAuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    /** 验证码有效期：5 分钟（毫秒） */
    private static final long CODE_TTL_MS = 5 * 60 * 1000L;

    /**
     * 演示环境用内存暂存验证码：手机号 → (验证码, 过期时间)。
     * 真实项目必须换成 Redis（多实例部署时内存不共享），这里只做单机教学演示。
     */
    private final ConcurrentHashMap<String, SmsCode> smsCodes = new ConcurrentHashMap<>();

    /** 一条验证码记录：验证码本身 + 过期时间戳 */
    private record SmsCode(String code, long expireAt) { }

    /**
     * 发送验证码（练习 1）
     *
     * 和原来的区别：
     *   1. 不再固定返回 123456，而是生成 6 位随机数（不足 6 位前面补 0）
     *   2. 不再把验证码放进接口响应，而是打印到控制台代替短信
     *   3. 验证码按手机号暂存，5 分钟有效，校验通过后立即失效
     *
     * 真实项目这里还应该：调用短信服务商接口、存进 Redis、做发送频率限制。
     */
    public void sendCode(String phone) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException("手机号格式不正确");
        }

        // ★ 练习 1 提示的写法：%06d 保证随机数不足 6 位时前面补 0
        String code = String.format("%06d", new Random().nextInt(1000000));

        // 按手机号暂存，登录时要用同一个码校验；5 分钟后自动过期
        smsCodes.put(phone, new SmsCode(code, System.currentTimeMillis() + CODE_TTL_MS));

        // 打印到控制台代替发短信 —— 从控制台读取验证码填到登录接口
        log.info("【演示短信】手机号 {} 的验证码是：{}（{} 分钟内有效）", phone, code, CODE_TTL_MS / 60000);
    }

    /**
     * 登录 / 注册
     */
    public UserLoginVO login(UserLoginDTO dto) {
        // ① 校验验证码：按手机号取暂存的码，检查是否过期、是否一致
        SmsCode smsCode = smsCodes.get(dto.getPhone());
        if (smsCode == null || smsCode.expireAt() < System.currentTimeMillis()) {
            smsCodes.remove(dto.getPhone());
            throw new BusinessException("验证码已过期，请重新发送");
        }
        if (!smsCode.code().equals(dto.getCode())) {
            throw new BusinessException("验证码不正确");
        }
        // 校验通过后立刻作废，防止同一个验证码被反复使用
        smsCodes.remove(dto.getPhone());

        // ② 按手机号查人
        User user = userMapper.getByPhone(dto.getPhone());
        boolean isNew = false;

        // ③ 查不到 —— 这就是新用户，就地完成注册
        if (user == null) {
            user = new User();
            user.setPhone(dto.getPhone());
            // 昵称自动生成：食光用户 + 手机后四位，例如「食光用户1111」
            user.setName("食光用户" + dto.getPhone().substring(7));
            userMapper.insert(user);
            isNew = true;
        }

        // ④ 签发用户端令牌（用 user-secret，管理端接口验不过）
        String token = jwtUtil.createUserToken(user.getId());
        return new UserLoginVO(token, user.getId(), user.getPhone(), user.getName(), isNew);
    }

    public User getById(Long id) {
        return userMapper.getById(id);
    }
}
