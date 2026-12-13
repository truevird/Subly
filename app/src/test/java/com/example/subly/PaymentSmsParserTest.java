package com.example.subly;

import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class PaymentSmsParserTest {
    private static final LocalDate RECEIVED_DATE = LocalDate.of(2026, 12, 7);
    private static final String[] SERVICES = {"넷플릭스", "Netflix", "티빙", "TVING", "멜론", "Melon"};

    @Test
    public void cardApprovalRequiresKnownServiceName() {
        String approval = "[Web발신] 현대카드(5678)해외승인 김*수님 14,900원 (KRW) 12/07 11:30 ";
        assertNull(PaymentSmsParser.parse(approval + "apple.com", SERVICES, RECEIVED_DATE));
        assertNull(PaymentSmsParser.parse(approval + "www.apple.com", SERVICES, RECEIVED_DATE));
        assertPayment(approval + "Netflix", "Netflix", 14900, RECEIVED_DATE);
    }

    @Test
    public void cardApprovalIgnoresCumulativeTotalInEitherLayout() {
        String sms = String.join("\n", "[Web발신]", "신한카드(1234)승인", "김*수님", "14,900원(일시불)",
                "12/07 11:30", "넷플릭스서비시스코리아", "누적124,500원");
        assertPayment(sms, "넷플릭스", 14900, RECEIVED_DATE);
        assertPayment(sms.replace('\n', ' '), "넷플릭스", 14900, RECEIVED_DATE);
    }

    @Test
    public void naverPaymentReadsLabeledAmountAndPaidDate() {
        String sms = String.join("\n",
                "[네이버페이] 정기결제 완료 김*수님, 정기결제가 정상적으로 완료되었습니다.",
                "- 결제처: 티빙(TVING)", "- 상품명: 스탠다드 정기권", "- 결제금액: 13,500원",
                "- 결제수단: 국민카드(1234) 일시불", "- 결제일시: 2026.12.07 11:30:12",
                "- 다음 결제예정일: 2027.01.07");
        assertPayment(sms, "티빙", 13500, RECEIVED_DATE);
        assertPayment(sms.replace('\n', ' '), "티빙", 13500, RECEIVED_DATE);
    }

    @Test
    public void kakaoPaymentReadsMerchantAndApprovalDate() {
        String sms = String.join("\n",
                "[카카오페이] 정기결제 안내 요청하신 정기결제가 완료되었습니다.",
                "- 가맹점: 멜론(Melon)", "- 상품명: 스트리밍 클럽 정기결제",
                "- 결제금액: 8,690원", "- 결제수단: 카카오페이머니 (또는 연결된 카드명)",
                "- 승인일시: 2026/12/07 11:30");
        assertPayment(sms, "멜론", 8690, RECEIVED_DATE);
    }

    @Test
    public void unknownRecurringServiceRequiresInputAndNextDateIsNotPaidDate() {
        assertPayment("[네이버페이] 정기결제 완료 결제처: 미확인 가맹점 결제금액: 5,000원 "
                + "다음 결제예정일: 2027.01.07", "", 5000, null);
    }

    @Test
    public void inlinePaymentStillWorksAndInfersPreviousYear() {
        assertPayment("12/07 10:55 NETFLIX 13,500원 승인 누적25,000원", "Netflix", 13500, RECEIVED_DATE);

        PaymentSmsParser.ParsedPayment payment = PaymentSmsParser.parse(
                "12/31 10:55 NETFLIX 13,500원 승인", SERVICES, LocalDate.of(2027, 1, 1)
        );
        assertNotNull(payment);
        assertEquals(LocalDate.of(2026, 12, 31), payment.paidDate);
    }

    @Test
    public void rejectsCancellationUnconfirmedPaymentForeignCurrencyAndAmbiguousAmounts() {
        String[] ignored = {
                "[Web발신] 신한카드(1234)승인 취소 14,900원 12/07 11:30 넷플릭스",
                "[네이버페이] 정기결제가 취소되었습니다. 결제처: 티빙 결제금액: 13,500원",
                "[카카오페이] 정기결제 안내 가맹점: 멜론 결제금액: 8,690원",
                "[Web발신] 현대카드(5678)해외승인 14.90 USD 12/07 11:30 Netflix",
                "[Web발신] 신한카드(1234)승인 14,900원 15,000원 12/07 11:30 넷플릭스",
                "[Web발신] 신한카드(1234)승인 12/07 11:30 넷플릭스 누적124,500원",
                "[Web발신] 현대카드(5678)해외승인 14,900원 12/07 11:30 apple.com.example",
                "[Web발신] 신한카드(1234)승인 14,900원 12/07 11:30 편의점"
        };
        for (String sms : ignored) {
            assertNull(sms, PaymentSmsParser.parse(sms, SERVICES, RECEIVED_DATE));
        }
    }

    private static void assertPayment(String sms, String serviceName, long amount, LocalDate paidDate) {
        PaymentSmsParser.ParsedPayment payment = PaymentSmsParser.parse(sms, SERVICES, RECEIVED_DATE);
        assertNotNull(sms, payment);
        assertEquals(serviceName, payment.serviceName);
        assertEquals(amount, payment.amount);
        assertEquals(paidDate, payment.paidDate);
    }
}
