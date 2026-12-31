package com.bilipay.controller;

import com.bilipay.exception.BusinessException;
import com.bilipay.model.Order;
import com.bilipay.model.PaymentResult;
import com.bilipay.model.RefundRequest;
import com.bilipay.service.MerchantService;
import com.bilipay.service.PaymentPlatformService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.extern.log4j.Log4j2;
import java.util.HashMap;
import java.util.Map;

/**
 * 支付接口控制器（完整详细版）
 *
 * 提供三个核心接口：
 * 1. 发起支付   POST /api/payment/pay
 * 2. 查询订单   GET  /api/payment/query/{orderNo}
 * 3. 申请退款   POST /api/payment/refund
 */
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
@Log4j2
public class PaymentController {

    private final MerchantService merchantService;
    private final PaymentPlatformService platformService;


    /**
     * 1. 发起支付接口
     *
     * 请求示例：
     * POST /api/payment/pay
     * Content-Type: application/json
     * {
     *   "orderNo": "ORDER20251231001",
     *   "amount": "299.00",
     *   "subject": "测试商品",
     *   "cardNo": "6228480402564890018",
     *   "cardHolder": "张三"
     * }
     */
    @PostMapping("/pay")
    public ResponseEntity<Map<String, Object>> pay(@RequestBody Map<String, String> body) {
        log.info("\n【Controller】收到支付请求");

        // ========== 1. 参数校验 ==========
        String orderNo = body.get("orderNo");
        String amount = body.get("amount");
        String subject = body.get("subject");
        String cardNo = body.get("cardNo");
        String cardHolder = body.get("cardHolder");

        if (isBlank(orderNo)) {
            throw new BusinessException("PARAM_ERROR", "订单号不能为空");
        }
        if (isBlank(amount)) {
            throw new BusinessException("PARAM_ERROR", "金额不能为空");
        }
        if (isBlank(subject)) {
            throw new BusinessException("PARAM_ERROR", "商品标题不能为空");
        }
        if (isBlank(cardNo) || cardNo.length() < 16) {
            throw new BusinessException("PARAM_ERROR", "银行卡号格式不正确");
        }
        if (isBlank(cardHolder)) {
            throw new BusinessException("PARAM_ERROR", "持卡人姓名不能为空");
        }

        try {
            // ========== 2. 创建订单对象 ==========
            Order order = new Order(orderNo, amount, subject, cardNo, cardHolder);

            // ========== 3. 商户侧：加密隐私数据 + 签名 ==========
            log.info("【Controller】调用商户服务进行加密和签名");
            var payRequest = merchantService.createPaymentRequest(order);

            // ========== 4. 支付平台处理（验签、解密、调银行、更新订单） ==========
            log.info("【Controller】调用支付平台处理支付");
            Map<String, String> notifyData = platformService.processPayment(payRequest);

            // ========== 5. 模拟商户收到异步通知并验签 ==========
            var notifydata = new PaymentResult();
            notifydata.setAmount(notifyData.get("amount"));
            notifydata.setStatus(notifyData.get("status"));
            notifydata.setOrderNo(notifyData.get("orderNo"));
            notifydata.setPlatformTradeNo(notifyData.get("platformTradeNo"));
            notifydata.setSignature(notifyData.get("signature"));
            boolean notifyVerified = merchantService.verifyNotify(
                    notifydata
            );

            // ========== 6. 构造返回给调用方的结果 ==========
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "支付成功");
            result.put("orderNo", notifyData.get("orderNo"));
            result.put("amount", notifyData.get("amount"));
            result.put("status", notifyData.get("status"));
            result.put("platformTradeNo", notifyData.get("platformTradeNo"));
            result.put("bankTradeNo", notifyData.get("bankTradeNo"));
            result.put("notifyVerified", notifyVerified);

            log.info("【Controller】支付流程完成，返回结果");
            return ResponseEntity.ok(result);

        } catch (BusinessException e) {
            // 业务异常直接抛出，由全局异常处理器统一处理
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new BusinessException("SYSTEM_ERROR", "系统异常：" + e.getMessage());
        }
    }

    /**
     * 2. 查询订单接口
     *
     * 请求示例：
     * GET /api/payment/query/ORDER20251231001
     */
    @GetMapping("/query/{orderNo}")
    public ResponseEntity<Map<String, Object>> query(@PathVariable String orderNo) {
        System.out.println("【Controller】收到订单查询请求，订单号: " + orderNo);

        if (isBlank(orderNo)) {
            throw new BusinessException("PARAM_ERROR", "订单号不能为空");
        }

        Order order = platformService.queryOrder(orderNo);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("orderNo", order.getOrderNo());
        result.put("amount", order.getAmount());
        result.put("subject", order.getSubject());
        result.put("status", order.getStatus());
        result.put("platformTradeNo", order.getPlatformTradeNo());
        result.put("bankTradeNo", order.getBankTradeNo());
        result.put("cardNo", maskCard(order.getCardNo()));  // 返回时脱敏
        result.put("cardHolder", order.getCardHolder());

        return ResponseEntity.ok(result);
    }

    /**
     * 3. 申请退款接口
     *
     * 请求示例：
     * POST /api/payment/refund
     * {
     *   "orderNo": "ORDER20251231001",
     *   "amount": "299.00",
     *   "refundNo": "REFUND20251231001"
     * }
     */
    @PostMapping("/refund")
    public ResponseEntity<Map<String, Object>> refund(@RequestBody Map<String, String> body) {
        System.out.println("\n【Controller】收到退款请求");

        String orderNo = body.get("orderNo");
        String amount = body.get("amount");
        String refundNo = body.get("refundNo");

        // 参数校验
        if (isBlank(orderNo)) {
            throw new BusinessException("PARAM_ERROR", "订单号不能为空");
        }
        if (isBlank(amount)) {
            throw new BusinessException("PARAM_ERROR", "退款金额不能为空");
        }
        if (isBlank(refundNo)) {
            throw new BusinessException("PARAM_ERROR", "退款单号不能为空");
        }

        try {
            // 1. 商户生成退款请求（带签名）
            RefundRequest refundRequest = merchantService.createRefundRequest(orderNo, amount, refundNo);

            // 2. 支付平台处理退款
            var refundrequest = new HashMap<String,String>();
            refundrequest.put("orderNo",refundRequest.getOrderNo());
            refundrequest.put("amount", refundRequest.getRefundAmount());
            refundrequest.put("refundNo",refundRequest.getRefundNo());
            refundrequest.put("signature",refundRequest.getSignature());

            Map<String, String> refundResult = platformService.processRefund(refundrequest);

            // 3. 构造返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "退款成功");
            result.put("orderNo", orderNo);
            result.put("refundNo", refundNo);
            result.put("bankRefundResult", refundResult);

            System.out.println("【Controller】退款流程完成");
            return ResponseEntity.ok(result);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new BusinessException("SYSTEM_ERROR", "退款系统异常：" + e.getMessage());
        }
    }

    // ==================== 工具方法 ====================

    private boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    private String maskCard(String cardNo) {
        if (cardNo == null || cardNo.length() < 8) {
            return "****";
        }
        return cardNo.substring(0, 4) + " **** **** " + cardNo.substring(cardNo.length() - 4);
    }
}