/**
 * DRIVING ADAPTER — REST API dùng {@code com.sun.net.httpserver.HttpServer} CÓ SẴN trong JDK.
 *
 * <p>Mục đích sư phạm: chứng minh REST KHÔNG đồng nghĩa với Spring. Một driving adapter chỉ có
 * đúng MỘT nhiệm vụ — <b>dịch giao thức ngoài (HTTP) thành lời gọi input port</b> và dịch ngược
 * kết quả/â exception thành đáp ứng HTTP:</p>
 * <ul>
 *   <li>{@link com.acme.bank.domain.AccountNotFoundException} → 404</li>
 *   <li>{@link com.acme.bank.domain.ThresholdExceededException} → 422</li>
 *   <li>tham số sai ({@link IllegalArgumentException}) → 400</li>
 *   <li>không đủ số dư (use case trả về {@code false}) → 409</li>
 * </ul>
 *
 * <p>TUYỆT ĐỐI không có quy tắc nghiệp vụ tại đây. Adapter chỉ phụ thuộc các interface ở
 * {@code application.port.in} — không hề biết class service cụ thể nào hiện thực chúng.</p>
 */
package com.acme.bank.adapter.in.rest;
