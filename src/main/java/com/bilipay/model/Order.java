package com.bilipay.model;


import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "t_order")
public class Order {

    @Id
    private String orderNo;

    private String amount;
    private String subject;
    private String cardNo;          // 演示用，真实系统不应明文存卡号
    private String cardHolder;

    private String status;          // WAIT_PAY / SUCCESS / REFUNDED
    private String platformTradeNo;
    private String bankTradeNo;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @PrePersist
    public void prePersist() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
        if (this.status == null) {
            this.status = "WAIT_PAY";
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updateTime = LocalDateTime.now();
    }

    // 构造方法、Getter、Setter 省略（可用Lombok @Data）
    public Order() {}

    public Order(String orderNo, String amount, String subject, String cardNo, String cardHolder) {
        this.orderNo = orderNo;
        this.amount = amount;
        this.subject = subject;
        this.cardNo = cardNo;
        this.cardHolder = cardHolder;
    }

    // 请自行补全所有 getter/setter
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getAmount() { return amount; }
    public void setAmount(String amount) { this.amount = amount; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getCardNo() { return cardNo; }
    public void setCardNo(String cardNo) { this.cardNo = cardNo; }
    public String getCardHolder() { return cardHolder; }
    public void setCardHolder(String cardHolder) { this.cardHolder = cardHolder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPlatformTradeNo() { return platformTradeNo; }
    public void setPlatformTradeNo(String platformTradeNo) { this.platformTradeNo = platformTradeNo; }
    public String getBankTradeNo() { return bankTradeNo; }
    public void setBankTradeNo(String bankTradeNo) { this.bankTradeNo = bankTradeNo; }
    public LocalDateTime getCreateTime() { return createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
}
