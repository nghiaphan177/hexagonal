/**
 * COMPOSITION ROOT — điểm DUY NHẤT trong toàn hệ thống được phép biết về TẤT CẢ các module
 * (domain, application, mọi adapter) để RÁP chúng lại với nhau.
 *
 * <p>Ở đây ta tiêm phụ thuộc bằng TAY ({@code new ...}) trong {@link com.acme.bank.bootstrap.CompositionRoot}.
 * Mục đích sư phạm: cho bạn THẤY chính xác cơ chế Dependency Injection — thứ mà Spring làm hộ bằng
 * {@code @Component}/{@code @Bean}/{@code @Autowired}. Khi bạn hiểu phần thủ công này, Spring chỉ còn là
 * "máy ráp tự động" của đúng cái graph phụ thuộc bạn đang thấy.</p>
 *
 * <p>Hai {@code main()}: {@link com.acme.bank.bootstrap.PlainCliApplication} (chạy demo CLI) và
 * {@link com.acme.bank.bootstrap.HttpServerApplication} (mở REST API). Cùng một lõi, khác adapter vào.</p>
 */
package com.acme.bank.bootstrap;
