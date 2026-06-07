/**
 * DRIVEN ADAPTER — lưu trữ trong bộ nhớ (RAM).
 *
 * <p>Cài đặt {@link com.acme.bank.application.port.out.LoadAccountPort} và
 * {@link com.acme.bank.application.port.out.UpdateAccountStatePort}. Quan trọng về mặt sư phạm:
 * adapter có MÔ HÌNH LƯU TRỮ riêng (các bản ghi {@code Stored...}) TÁCH BIỆT mô hình miền, và
 * dịch qua lại khi nạp/ghi. Nhờ "anti-corruption" này, chi tiết lưu trữ không rò rỉ vào lõi.</p>
 *
 * <p>Cùng cặp port với {@code adapter-out-persistence-jdbc} ⇒ bootstrap có thể TRÁO giữa hai bản
 * mà không sửa một dòng nào của domain/application. Đó chính là lời hứa của Ports &amp; Adapters.</p>
 */
package com.acme.bank.adapter.out.persistence.inmemory;
