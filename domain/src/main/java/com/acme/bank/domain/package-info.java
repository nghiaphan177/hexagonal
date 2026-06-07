/**
 * LÕI NGHIỆP VỤ (Domain) — trung tâm tuyệt đối của lục giác.
 *
 * <p>Bất biến #1 của kiến trúc: gói này KHÔNG được phép import bất cứ thứ gì thuộc
 * {@code application}, {@code adapter} hay framework (Spring, JPA, Jackson...). Chỉ dùng JDK thuần.
 * Quy tắc này được ÉP tự động bởi module {@code architecture-tests} (ArchUnit).</p>
 *
 * <p>Ở đây sống các khái niệm DDD:
 * <ul>
 *   <li><b>Aggregate Root</b>: {@link com.acme.bank.domain.Account} — người gác cổng bất biến.</li>
 *   <li><b>Value Object</b>: {@link com.acme.bank.domain.Money}, {@link com.acme.bank.domain.AccountId}.</li>
 *   <li><b>Domain Event</b>: {@link com.acme.bank.domain.MoneyTransferredEvent}.</li>
 *   <li><b>Domain Exception</b>: vi phạm quy tắc nghiệp vụ.</li>
 * </ul>
 * Vì sao quan trọng: lõi không phụ thuộc công nghệ ⇒ test cực nhanh, sống lâu hơn mọi framework.</p>
 */
package com.acme.bank.domain;
