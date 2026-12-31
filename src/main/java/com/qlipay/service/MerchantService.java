package com.qlipay.service;


import com.qlipay.crypto.CryptoUtils;
import com.qlipay.model.Order;
import com.qlipay.model.PaymentResult;
import com.qlipay.model.RefundRequest;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;


@Service
public class MerchantService {

    private final PrivateKey merchantPrivateKey;
    private final PublicKey merchantPublicKey;
    private final PublicKey platformPublicKey;

    public MerchantService(PrivateKey merchantPrivateKey, PublicKey merchantPublicKey, PublicKey platformPublicKey) {
        this.merchantPrivateKey = merchantPrivateKey;
        this.merchantPublicKey = merchantPublicKey;
        this.platformPublicKey = platformPublicKey;
    }

    /**
     * 创建支付请求（加密隐私数据 + 签名）
     */
    public Map<String,String> createPaymentRequest(Order order) throws Exception {
        // 1. 生成随机 AES 密钥
        SecretKey aesKey = CryptoUtils.generateAESKey();

        // 2. AES 加密隐私数据
        String sensitive = order.getCardNo() + "|" + order.getCardHolder();
        String encryptedSensitive = CryptoUtils.aesEncrypt(sensitive, aesKey);

        // 3. 用支付平台公钥加密 AES 密钥
        String encryptedAesKey = CryptoUtils.rsaEncrypt(aesKey.getEncoded(), platformPublicKey);

        // 4. 构造签名内容并签名
        String content = order.getOrderNo() + "|" + order.getAmount() + "|" + order.getSubject()
                + "|" + encryptedSensitive + "|" + encryptedAesKey;
        String signature = CryptoUtils.sign(content, merchantPrivateKey);

        var request= new HashMap<String,String>();
        request.put("orderNo",order.getOrderNo());
        request.put("amount",order.getAmount());
        request.put("subject",order.getSubject());
        request.put("encryptedSensitiveData",encryptedSensitive);
        request.put("encryptedAesKey",encryptedAesKey);
        request.put("signature",signature);
        request.put("merchantPublicKey",CryptoUtils.keyToBase64(merchantPublicKey));

        return request;
    }

    /**
     * 验证支付平台异步通知
     */
    public boolean verifyNotify(PaymentResult result) throws Exception {
        String content = result.getOrderNo() + "|" + result.getAmount() + "|"
                + result.getStatus() + "|" + result.getPlatformTradeNo();
        return CryptoUtils.verify(content, result.getSignature(), platformPublicKey);
    }

    /**
     * 发起退款请求
     */
    public RefundRequest createRefundRequest(String orderNo, String refundAmount, String refundNo) throws Exception {
        String content = orderNo + "|" + refundAmount + "|" + refundNo;
        String signature = CryptoUtils.sign(content, merchantPrivateKey);

        RefundRequest request = new RefundRequest();
        request.setOrderNo(orderNo);
        request.setRefundAmount(refundAmount);
        request.setRefundNo(refundNo);
        request.setSignature(signature);
        return request;
    }
}