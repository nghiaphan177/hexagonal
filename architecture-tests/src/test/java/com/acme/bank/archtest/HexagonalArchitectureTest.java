package com.acme.bank.archtest;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * FITNESS FUNCTIONS — quy tắc kiến trúc dưới dạng TEST.
 *
 * <p>Nếu một lập trình viên (hoặc chính bạn lúc vội) lỡ tay phá quy tắc phụ thuộc — ví dụ import
 * Spring/JDBC vào domain, hay để application gọi thẳng adapter — các test này sẽ ĐỎ ngay trong CI.
 * Đây là cách doanh nghiệp chống "architecture erosion" (kiến trúc bị bào mòn theo thời gian):
 * biến nguyên tắc trên giấy thành ràng buộc tự động kiểm chứng.</p>
 *
 * <p>Phân tích toàn bộ class chính của mọi module (architecture-tests phụ thuộc tất cả), bỏ qua test.</p>
 */
@AnalyzeClasses(packages = "com.acme.bank", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

    /** Quy tắc phân lớp: mũi tên phụ thuộc chỉ được trỏ TỪ ngoài VÀO trong. */
    @ArchTest
    static final ArchRule quy_tac_phan_lop_hexagonal =
            layeredArchitecture().consideringAllDependencies()
                    .layer("Domain").definedBy("com.acme.bank.domain..")
                    .layer("Application").definedBy("com.acme.bank.application..")
                    .layer("AdaptersIn").definedBy("com.acme.bank.adapter.in..")
                    .layer("AdaptersOut").definedBy("com.acme.bank.adapter.out..")
                    .layer("Bootstrap").definedBy("com.acme.bank.bootstrap..")

                    .whereLayer("Domain")
                    .mayOnlyBeAccessedByLayers("Application", "AdaptersIn", "AdaptersOut", "Bootstrap")
                    .whereLayer("Application")
                    .mayOnlyBeAccessedByLayers("AdaptersIn", "AdaptersOut", "Bootstrap")
                    .whereLayer("AdaptersIn").mayOnlyBeAccessedByLayers("Bootstrap")
                    .whereLayer("AdaptersOut").mayOnlyBeAccessedByLayers("Bootstrap")
                    .whereLayer("Bootstrap").mayNotBeAccessedByAnyLayer();

    /** Lõi nghiệp vụ phải TUYỆT ĐỐI sạch: không framework, không hạ tầng, không lớp ngoài. */
    @ArchTest
    static final ArchRule domain_phai_doc_lap_cong_nghe =
            noClasses().that().resideInAPackage("com.acme.bank.domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.acme.bank.application..",
                            "com.acme.bank.adapter..",
                            "com.acme.bank.bootstrap..",
                            "java.sql..", "javax.sql..", "com.sun..",
                            "org.springframework..", "jakarta..", "javax.persistence..")
                    .because("Domain là trung tâm lục giác — không được biết gì về application/adapter/framework");

    /** Application chỉ được phụ thuộc domain (+ JDK), KHÔNG được biết adapter hay công nghệ cụ thể. */
    @ArchTest
    static final ArchRule application_khong_biet_adapter_va_framework =
            noClasses().that().resideInAPackage("com.acme.bank.application..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.acme.bank.adapter..",
                            "com.acme.bank.bootstrap..",
                            "java.sql..", "javax.sql..", "com.sun..",
                            "org.springframework..", "jakarta..", "javax.persistence..")
                    .because("Chi tiết hạ tầng phải nằm SAU output port; application chỉ điều phối domain");

    /** Driving adapter (in) và driven adapter (out) không được phụ thuộc lẫn nhau. */
    @ArchTest
    static final ArchRule cac_adapter_khong_phu_thuoc_lan_nhau =
            noClasses().that().resideInAPackage("com.acme.bank.adapter.in..")
                    .should().dependOnClassesThat().resideInAPackage("com.acme.bank.adapter.out..")
                    .because("Adapter vào và adapter ra độc lập — chỉ gặp nhau ở composition root");

    /** Không có phụ thuộc vòng giữa các nhánh package. */
    @ArchTest
    static final ArchRule khong_co_phu_thuoc_vong =
            slices().matching("com.acme.bank.(*)..").should().beFreeOfCycles();

    /** Output port là hợp đồng SPI ⇒ phải là interface. */
    @ArchTest
    static final ArchRule output_port_phai_la_interface =
            classes().that().resideInAPackage("com.acme.bank.application.port.out..")
                    .and().doNotHaveSimpleName("package-info")
                    .should().beInterfaces()
                    .because("Output port để adapter ngoài cài đặt — bắt buộc là interface");

    /** Use case (input port) đặt tên *UseCase ⇒ phải là interface. */
    @ArchTest
    static final ArchRule use_case_phai_la_interface =
            classes().that().resideInAPackage("com.acme.bank.application.port.in..")
                    .and().haveSimpleNameEndingWith("UseCase")
                    .should().beInterfaces();

    /** Query (input port) đặt tên *Query ⇒ phải là interface. */
    @ArchTest
    static final ArchRule query_phai_la_interface =
            classes().that().resideInAPackage("com.acme.bank.application.port.in..")
                    .and().haveSimpleNameEndingWith("Query")
                    .should().beInterfaces();

    /** Class *Service (cài đặt use case) phải nằm trong application.service. */
    @ArchTest
    static final ArchRule service_phai_nam_trong_application_service =
            classes().that().haveSimpleNameEndingWith("Service")
                    .should().resideInAPackage("com.acme.bank.application.service..")
                    .because("Application service là nơi DUY NHẤT cài đặt logic điều phối use case");
}
