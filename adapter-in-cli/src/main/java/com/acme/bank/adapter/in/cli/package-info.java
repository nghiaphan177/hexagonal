/**
 * DRIVING ADAPTER — giao diện dòng lệnh (CLI).
 *
 * <p>Cùng vai trò với REST adapter nhưng đầu vào là {@code argv}, đầu ra là console. Đặt cạnh
 * {@code adapter-in-rest}, nó cho thấy trực quan: MỘT use case có thể bị "lái" bởi nhiều giao diện
 * khác nhau mà lõi không đổi một dòng. Adapter dịch lệnh → input port và dịch exception → thông báo
 * thân thiện cho người dùng cuối.</p>
 */
package com.acme.bank.adapter.in.cli;
