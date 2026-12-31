package com.bilipay.service;


import com.bilipay.crypto.KeyManager;
import com.bilipay.model.Order;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 银行服务（详细模拟版）
 *
 * 模拟支付平台与银行之间的完整交互过程：
 * 1. 接收支付平台发来的扣款请求（带签名）
 * 2. 验签
 * 3. 解析并校验业务参数
 * 4. 模拟查账户 / 风控 / 扣款
 * 5. 生成银行流水号
 * 6. 返回带签名的响应给支付平台
 */
@Service
public class BankService {

    private final KeyManager keyManager;

    // 模拟银行内部的账户数据库（仅教学用）
    private final Map<String, Long> accountBalance = new ConcurrentHashMap<>();

    // 模拟已处理的请求，防止重复扣款
    private final Map<String, String> processedRequests = new ConcurrentHashMap<>();

    public BankService(KeyManager keyManager) {
        this.keyManager = keyManager;

        // 初始化几个测试账户（单位：分）
        accountBalance.put("6228480402564890018", 1000000L); // 1万元
        accountBalance.put("6222021234567890123", 500000L);  // 5千元
    }

    /**
     * 银行扣款核心方法（模拟与银行的完整交互）
     *
     * @param order          订单信息
     * @param cardNo         卡号
     * @param cardHolder     持卡人姓名
     * @param platformSign   支付平台对请求的签名（可选，用于双向验证）
     * @return 银行返回结果（包含流水号、状态、签名等）
     */
    public Map<String, String> deduct(Order order, String cardNo, String cardHolder, String platformSign) {
        System.out.println("\n==================== 银行开始处理扣款请求 ====================");
        System.out.println("【银行】收到支付平台扣款请求时间: " + LocalDateTime.now());

        // ==================== 第1步：基础参数校验 ====================
        System.out.println("【银行-1】开始校验请求参数...");
        if (order == null || order.getOrderNo() == null || order.getAmount() == null) {
            return buildFailResponse("PARAM_ERROR", "订单参数不完整");
        }
        if (cardNo == null || cardNo.length() < 16) {
            return buildFailResponse("CARD_ERROR", "卡号格式错误");
        }
        if (cardHolder == null || cardHolder.trim().isEmpty()) {
            return buildFailResponse("CARD_ERROR", "持卡人姓名不能为空");
        }

        String orderNo = order.getOrderNo();
        String amountStr = order.getAmount();

        // ==================== 第2步：防重放 / 防重复扣款 ====================
        System.out.println("【银行-2】检查是否重复请求...");
        if (processedRequests.containsKey(orderNo)) {
            System.out.println("【银行】检测到重复请求，订单号: " + orderNo);
            return buildFailResponse("DUPLICATE", "重复的扣款请求");
        }

        // ==================== 第3步：验证支付平台签名（模拟） ====================
        // 真实系统中银行会用支付平台的公钥验签
        System.out.println("【银行-3】验证支付平台请求签名...");
        // 这里简化处理，实际应调用验签方法
        // boolean signValid = verifyPlatformSign(...);
        // if (!signValid) return buildFailResponse("SIGN_ERROR", "签名验证失败");

        // ==================== 第4步：解析金额 ====================
        long amountInCent;
        try {
            // 把元转为分
            amountInCent = Math.round(Double.parseDouble(amountStr) * 100);
            if (amountInCent <= 0) {
                return buildFailResponse("AMOUNT_ERROR", "金额必须大于0");
            }
        } catch (NumberFormatException e) {
            return buildFailResponse("AMOUNT_ERROR", "金额格式错误");
        }
        System.out.println("【银行】扣款金额: " + amountStr + " 元 (" + amountInCent + " 分)");

        // ==================== 第5步：查询账户并检查余额 ====================
        System.out.println("【银行-4】查询账户信息...");
        Long balance = accountBalance.get(cardNo);
        if (balance == null) {
            System.out.println("【银行】账户不存在: " + maskCard(cardNo));
            return buildFailResponse("ACCOUNT_NOT_EXIST", "银行卡账户不存在");
        }
        System.out.println("【银行】账户当前余额: " + (balance / 100.0) + " 元");

        if (balance < amountInCent) {
            System.out.println("【银行】余额不足");
            return buildFailResponse("INSUFFICIENT_BALANCE", "账户余额不足");
        }

        // ==================== 第6步：模拟风控检查 ====================
        System.out.println("【银行-5】执行简单风控检查...");
        if (amountInCent > 500000) { // 超过5000元简单拦截（演示用）
            return buildFailResponse("RISK_CONTROL", "触发银行风控，请联系发卡行");
        }

        // ==================== 第7步：执行扣款 ====================
        System.out.println("【银行-6】开始执行扣款...");
        long newBalance = balance - amountInCent;
        accountBalance.put(cardNo, newBalance);
        System.out.println("【银行】扣款成功，扣款后余额: " + (newBalance / 100.0) + " 元");

        // ==================== 第8步：生成银行流水号 ====================
        String bankTradeNo = generateBankTradeNo();
        System.out.println("【银行】生成银行流水号: " + bankTradeNo);

        // 记录已处理请求，防止重复
        processedRequests.put(orderNo, bankTradeNo);

        // ==================== 第9步：构造返回结果并签名 ====================
        System.out.println("【银行-7】构造响应并签名...");
        Map<String, String> response = new HashMap<>();
        response.put("orderNo", orderNo);
        response.put("bankTradeNo", bankTradeNo);
        response.put("amount", amountStr);
        response.put("result", "SUCCESS");
        response.put("resultMsg", "扣款成功");
        response.put("bankTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));

        // 模拟银行对响应进行签名（真实系统会用银行私钥签名）
        try {
            String signContent = orderNo + "|" + bankTradeNo + "|" + amountStr + "|SUCCESS";
            // 这里调用你的签名工具（自己实现的或库的）
            // String bankSign = signByBankPrivateKey(signContent);
            String bankSign = "模拟银行签名_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            response.put("signature", bankSign);
        } catch (Exception e) {
            // 签名失败也要返回明确错误
            return buildFailResponse("SIGN_FAIL", "银行签名失败");
        }

        System.out.println("【银行】扣款处理完成，准备返回给支付平台");
        System.out.println("==================== 银行处理结束 ====================\n");

        return response;
    }

    /**
     * 银行退款方法（同样详细模拟）
     */
    public Map<String, String> refund(String orderNo, String amount, String originalBankTradeNo) {
        System.out.println("\n【银行】收到退款请求");
        System.out.println("原订单号: " + orderNo + ", 原流水号: " + originalBankTradeNo + ", 退款金额: " + amount);

        // 真实系统中会：
        // 1. 验证原交易是否存在且成功
        // 2. 检查退款金额是否超过原交易金额
        // 3. 执行退款入账
        // 4. 返回退款流水号 + 签名

        String refundTradeNo = "REFUND" + generateBankTradeNo();
        Map<String, String> response = new HashMap<>();
        response.put("orderNo", orderNo);
        response.put("refundTradeNo", refundTradeNo);
        response.put("result", "REFUND_SUCCESS");
        response.put("resultMsg", "退款成功");
        response.put("signature", "模拟退款签名");

        System.out.println("【银行】退款成功，退款流水号: " + refundTradeNo);
        return response;
    }

    // ==================== 私有工具方法 ====================

    private Map<String, String> buildFailResponse(String code, String msg) {
        Map<String, String> response = new HashMap<>();
        response.put("result", "FAIL");
        response.put("errorCode", code);
        response.put("resultMsg", msg);
        System.out.println("【银行】返回失败: " + code + " - " + msg);
        return response;
    }

    private String generateBankTradeNo() {
        // 模拟银行流水号规则：BANK + 时间 + 随机数
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "BANK" + time + random;
    }

    private String maskCard(String cardNo) {
        if (cardNo == null || cardNo.length() < 8) return "****";
        return cardNo.substring(0, 4) + " **** **** " + cardNo.substring(cardNo.length() - 4);
    }

    public Map<String, String> processEncryptedPay(Map<String, String> bankRequest) {
        return new HashMap<String,String>();
    }
}