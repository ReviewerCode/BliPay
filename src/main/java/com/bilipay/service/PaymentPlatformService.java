package com.bilipay.service;

import com.bilipay.crypto.CryptoUtils;
import com.bilipay.crypto.KeyManager;
import com.bilipay.exception.BusinessException;
import com.bilipay.model.Order;
import com.bilipay.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 支付平台服务（详细版）
 *
 * 完整模拟支付平台的核心职责：
 * 1. 接收商户支付请求
 * 2. 验签
 * 3. 解密隐私数据
 * 4. 调用银行进行扣款
 * 5. 处理银行返回结果
 * 6. 更新订单状态
 * 7. 生成并签名异步通知给商户
 */

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.HashMap;
import java.util.Map;

/**
 * 支付平台服务 - 完整版
 * 重点：将顾客账号、密码、金额使用 AES + RSA 加密后发送给银行
 */
@Service
public class PaymentPlatformService {

    private final OrderRepository orderRepository;
    private final BankService bankService;
    private final KeyManager keyManager;

    public PaymentPlatformService(OrderRepository orderRepository,
                                  BankService bankService,
                                  KeyManager keyManager) {
        this.orderRepository = orderRepository;
        this.bankService = bankService;
        this.keyManager = keyManager;
    }

    /**
     * 处理商户支付请求（完整流程）
     */
    @Transactional
    public Map<String, String> processPayment(Map<String, String> merchantRequest) {
        System.out.println("\n#################### 支付平台开始处理支付 ####################");

        String orderNo = merchantRequest.get("orderNo");
        String amount = merchantRequest.get("amount");
        String subject = merchantRequest.get("subject");
        String encryptedSensitiveFromMerchant = merchantRequest.get("encryptedSensitive");
        String encryptedAesKeyFromMerchant = merchantRequest.get("encryptedAesKey");
        String merchantSignature = merchantRequest.get("signature");

        // ========== 1. 验证商户签名 ==========
        System.out.println("【支付平台】1. 验证商户签名...");
        String merchantSignContent = orderNo + "|" + amount + "|" + subject + "|"
                + encryptedSensitiveFromMerchant + "|" + encryptedAesKeyFromMerchant;

        boolean merchantSignValid;
        try {
            merchantSignValid = CryptoUtils.verify(
                    merchantSignContent,
                    merchantSignature,
                    keyManager.getMerchantPublicKey()
            );
        } catch (Exception e) {
            throw new BusinessException("SIGN_ERROR", "商户签名验证异常");
        }
        if (!merchantSignValid) {
            throw new BusinessException("SIGN_ERROR", "商户签名验证失败");
        }
        System.out.println("【支付平台】商户签名验证通过");

        // ========== 2. 解密商户发来的隐私数据（得到账号和密码） ==========
        System.out.println("【支付平台】2. 解密商户发来的顾客账号和密码...");
        String account;
        String password;
        try {
            byte[] aesKeyBytes = CryptoUtils.rsaDecrypt(
                    encryptedAesKeyFromMerchant,
                    keyManager.getPlatformPrivateKey()
            );
            SecretKey aesKey = new SecretKeySpec(aesKeyBytes, "AES");
            String sensitive = CryptoUtils.aesDecrypt(encryptedSensitiveFromMerchant, aesKey);

            // 约定格式：账号|密码
            String[] parts = sensitive.split("\\|");
            if (parts.length < 2) {
                throw new BusinessException("DATA_ERROR", "商户敏感数据格式错误");
            }
            account = parts[0];
            password = parts[1];
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("DECRYPT_ERROR", "解密商户数据失败: " + e.getMessage());
        }
        System.out.println("【支付平台】成功获取顾客账号: " + mask(account));

        // ========== 3. 创建订单 ==========
        Order order = new Order(orderNo, amount, subject, account, null);
        order.setStatus("PROCESSING");
        orderRepository.save(order);

        // ========== 4. 把账号+密码+金额 加密后发送给银行 ==========
        System.out.println("【支付平台】3. 开始将账号、密码、金额加密发送给银行...");
        Map<String, String> bankResponse;
        try {
            bankResponse = sendEncryptedRequestToBank(orderNo, amount, account, password);
        } catch (Exception e) {
            order.setStatus("FAIL");
            orderRepository.save(order);
            throw new BusinessException("BANK_ERROR", "调用银行失败: " + e.getMessage());
        }

        // ========== 5. 处理银行返回结果 ==========
        if (!"SUCCESS".equals(bankResponse.get("result"))) {
            order.setStatus("FAIL");
            orderRepository.save(order);
            throw new BusinessException(
                    bankResponse.getOrDefault("errorCode", "BANK_FAIL"),
                    bankResponse.getOrDefault("resultMsg", "银行扣款失败")
            );
        }

        // 银行扣款成功
        String bankTradeNo = bankResponse.get("bankTradeNo");
        System.out.println("【支付平台】银行扣款成功，流水号: " + bankTradeNo);

        // ========== 6. 更新订单状态 ==========
        order.setStatus("SUCCESS");
        order.setBankTradeNo(bankTradeNo);
        order.setPlatformTradeNo("PLT" + System.currentTimeMillis());
        orderRepository.save(order);

        // ========== 7. 构造返回给商户的异步通知数据 ==========
        Map<String, String> notify = new HashMap<>();
        notify.put("orderNo", order.getOrderNo());
        notify.put("amount", order.getAmount());
        notify.put("status", "SUCCESS");
        notify.put("platformTradeNo", order.getPlatformTradeNo());
        notify.put("bankTradeNo", bankTradeNo);

        String notifyContent = order.getOrderNo() + "|" + order.getAmount() + "|SUCCESS|" + order.getPlatformTradeNo();
        try {
            String platformSign = CryptoUtils.sign(notifyContent, keyManager.getPlatformPrivateKey());
            notify.put("signature", platformSign);
        } catch (Exception e) {
            throw new BusinessException("SIGN_ERROR", "生成商户通知签名失败");
        }

        System.out.println("#################### 支付平台处理完成 ####################\n");
        return notify;
    }

    /**
     * 核心方法：将顾客账号、密码、金额使用 AES+RSA 加密后发送给银行
     */
    private Map<String, String> sendEncryptedRequestToBank(String orderNo, String amount,
                                                           String account, String password) throws Exception {
        // 1. 组装敏感数据（账号|密码|金额）
        String sensitiveData = account + "|" + password + "|" + amount;

        // 2. 生成随机 AES 密钥
        SecretKey aesKey = CryptoUtils.generateAESKey();

        // 3. AES 加密敏感数据
        String encryptedSensitive = CryptoUtils.aesEncrypt(sensitiveData, aesKey);

        // 4. 用【银行公钥】RSA 加密 AES 密钥
        String encryptedAesKey = CryptoUtils.rsaEncrypt(
                aesKey.getEncoded(),
                keyManager.getBankPublicKey()
        );

        // 5. 构造签名内容并使用【平台私钥】签名
        String timestamp = String.valueOf(System.currentTimeMillis());
        String signContent = orderNo + "|" + encryptedSensitive + "|" + encryptedAesKey + "|" + timestamp;
        String signature = CryptoUtils.sign(signContent, keyManager.getPlatformPrivateKey());

        // 6. 组装请求发给银行
        Map<String, String> bankRequest = new HashMap<>();
        bankRequest.put("orderNo", orderNo);
        bankRequest.put("encryptedSensitive", encryptedSensitive);
        bankRequest.put("encryptedAesKey", encryptedAesKey);
        bankRequest.put("timestamp", timestamp);
        bankRequest.put("signature", signature);

        System.out.println("【支付平台】加密数据已准备完成，调用银行接口...");

        // 7. 调用银行
        Map<String, String> bankResponse = bankService.processEncryptedPay(bankRequest);

        // 8. 验证银行返回的签名
        if ("SUCCESS".equals(bankResponse.get("result"))) {
            String respContent = bankResponse.get("orderNo") + "|" +
                    bankResponse.get("bankTradeNo") + "|" +
                    bankResponse.get("amount") + "|SUCCESS";

            boolean bankSignValid = CryptoUtils.verify(
                    respContent,
                    bankResponse.get("signature"),
                    keyManager.getBankPublicKey()
            );
            if (!bankSignValid) {
                throw new BusinessException("BANK_SIGN_ERROR", "银行返回签名验证失败");
            }
            System.out.println("【支付平台】银行签名验证通过");
        }

        return bankResponse;
    }

    // 查询和退款方法保持之前的实现即可
    public Order queryOrder(String orderNo) {
        return orderRepository.findById(orderNo)
                .orElseThrow(() -> new BusinessException("ORDER_NOT_FOUND", "订单不存在"));
    }

    private String mask(String account) {
        if (account == null || account.length() < 8) return "****";
        return account.substring(0, 4) + " **** **** " + account.substring(account.length() - 4);
    }

    public Map<String, String> processRefund(HashMap<String, String> refundrequest) {
        return new HashMap<String,String>();
    }
}