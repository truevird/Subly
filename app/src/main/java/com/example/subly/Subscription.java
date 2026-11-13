package com.example.subly;

public class Subscription {

        private Integer id;
        // 구독 서비스 이름
        private String name;
        // 구독 서비스 카테고리
        private String category;
        // 구독 서비스 결제 금액
        private long amount;
        // 구독 서비스 결제 주기
        private String payment_cycle;
        // 구독 서비스 결제일
        private String billing_day;
        // 구독 서비스 결제 시작일
        private String startPayment_day;
        // 구독 서비스 결제 수단
        private String payment_method;
        // 구독 서비스 메모
        private String memo;
        // 구독 서비스 결제 활성화 여부
        private Integer subscribe_active;
        // 구독 서비스 알람 활성화 여부
        private Integer alarm_active;

        public Subscription(Integer id, String name, String category, long amount, String payment_cycle, String billing_day,
                            String startPayment_day, String payment_method, String memo,
                            Integer subscribe_active, Integer alarm_active){
                this.id = id;
                this.name = name;
                this.category = category;
                this.amount = amount;
                this.payment_cycle = payment_cycle;
                this.billing_day = billing_day;
                this.startPayment_day = startPayment_day;
                this.payment_method = payment_method;
                this.memo = memo;
                this.subscribe_active = subscribe_active;
                this.alarm_active = alarm_active;
        }

        public Subscription(Integer id, String name, String category, long amount, String payment_cycle,
                            String startPayment_day, String payment_method, String memo,
                            Integer subscribe_active, Integer alarm_active){
                this.id = id;
                this.name = name;
                this.category = category;
                this.amount = amount;
                this.payment_cycle = payment_cycle;
                this.startPayment_day = startPayment_day;
                this.payment_method = payment_method;
                this.memo = memo;
                this.subscribe_active = subscribe_active;
                this.alarm_active = alarm_active;

                

        }

        public Integer getId() {
                return id;
        }

        public String getName() {
                return name;
        }

        public String getCategory() {
                return category;
        }

        public long getAmount() {
                return amount;
        }

        public String getPaymentCycle() {
                return payment_cycle;
        }

        public String getBillingDay() {
                return billing_day;
        }

        public String getStartPaymentDay() {
                return startPayment_day;
        }

        public String getPaymentMethod() {
                return payment_method;
        }

        public String getMemo() {
                return memo;
        }

        public Integer getSubscribeActive() {
                return subscribe_active;
        }

        public Integer getAlarmActive() {
                return alarm_active;
        }
}