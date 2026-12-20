package com.soa.homecare.customer.feature.booking

fun getOptionsForService(serviceName: String): List<ServiceOptionItem> {
    return when {
        // 1. Chăm sóc người cao tuổi
        serviceName.contains("cao tuổi", ignoreCase = true) -> listOf(
            ServiceOptionItem("Chăm sóc theo ca (4h)", "Hỗ trợ sinh hoạt, ăn uống, nhắc uống thuốc, trò chuyện", 280_000L),
            ServiceOptionItem("Chăm sóc theo ngày (8h)", "Theo dõi sức khỏe, vệ sinh cá nhân, vận động nhẹ", 520_000L),
            ServiceOptionItem("Chăm sóc dài hạn / theo tuần", "Lịch cố định có điều phối viên theo dõi sát", 3_200_000L)
        )
        // 2. Điều dưỡng tại nhà
        serviceName.contains("điều dưỡng", ignoreCase = true) -> listOf(
            ServiceOptionItem("Thay băng & chăm sóc vết thương", "Thực hiện vô khuẩn tại nhà theo chỉ định", 220_000L),
            ServiceOptionItem("Theo dõi dấu hiệu sinh tồn & tiêm", "Huyết áp, đường huyết, tiêm thuốc theo y lệnh", 200_000L),
            ServiceOptionItem("Chăm sóc ống thông / đặt sonde", "Kiểm tra, vệ sinh và hướng dẫn người nhà", 300_000L)
        )
        // 3. Vật lý trị liệu
        serviceName.contains("vật lý trị liệu", ignoreCase = true) -> listOf(
            ServiceOptionItem("Phục hồi vận động cơ - khớp", "Xoa bóp trị liệu, kéo giãn, giảm đau cứng khớp", 320_000L),
            ServiceOptionItem("Tập đi & thăng bằng tại nhà", "Hỗ trợ tập đứng, bước đi, phòng tránh té ngã", 340_000L),
            ServiceOptionItem("Phục hồi sau tai biến / chấn thương", "Bài tập chuyên biệt theo từng giai đoạn", 380_000L)
        )
        // 4. Chăm sóc sau mổ
        serviceName.contains("sau mổ", ignoreCase = true) -> listOf(
            ServiceOptionItem("Chăm sóc vết mổ & dẫn lưu", "Kiểm tra dịch, thay băng, ngừa nhiễm trùng", 250_000L),
            ServiceOptionItem("Hỗ trợ vận động sớm sau phẫu thuật", "Trở mình, ngồi dậy, tập thở nhẹ an toàn", 290_000L),
            ServiceOptionItem("Theo dõi dinh dưỡng & hồi phục", "Ghi chép tình trạng hằng ngày cho gia đình", 310_000L)
        )
        // 5. Mẹ và bé
        serviceName.contains("mẹ và bé", ignoreCase = true) -> listOf(
            ServiceOptionItem("Chăm sóc mẹ sau sinh tại nhà", "Hỗ trợ hồi phục, massage thư giãn, gọi sữa", 350_000L),
            ServiceOptionItem("Tắm bé & massage sơ sinh", "Tắm ấm chuẩn an toàn, chăm sóc rốn và da bé", 240_000L),
            ServiceOptionItem("Gói combo mẹ & bé theo buổi", "Chăm sóc đồng thời cả mẹ và bé trong 1 buổi", 520_000L)
        )
        // 6. Đồng hành & hỗ trợ
        serviceName.contains("đồng hành", ignoreCase = true) -> listOf(
            ServiceOptionItem("Đưa đón & đi cùng khám bệnh", "Hỗ trợ làm thủ tục, lấy thuốc và di chuyển an toàn", 260_000L),
            ServiceOptionItem("Trò chuyện & bầu bạn tại nhà (4h)", "Đọc sách, đi dạo nhẹ, hỗ trợ tinh thần người bệnh", 230_000L),
            ServiceOptionItem("Hỗ trợ sinh hoạt & việc nhà nhẹ", "Dọn gọn phòng ngủ, giặt đồ và sắp xếp không gian", 250_000L)
        )
        // 7. Theo dõi sức khỏe
        serviceName.contains("theo dõi sức khỏe", ignoreCase = true) -> listOf(
            ServiceOptionItem("Đo chỉ số sinh tồn tại nhà", "Kiểm tra huyết áp, nhịp tim, SpO2, nhiệt độ, đường huyết", 180_000L),
            ServiceOptionItem("Gói theo dõi định kỳ theo tuần (3 buổi)", "Ghi sổ theo dõi chỉ số và báo cáo cho gia đình", 490_000L),
            ServiceOptionItem("Đánh giá sức khỏe tổng quát tại nhà", "Kiểm tra thể trạng, nguy cơ té ngã và tư vấn chăm sóc", 320_000L)
        )
        // 8. Hỗ trợ dùng thuốc
        serviceName.contains("dùng thuốc", ignoreCase = true) -> listOf(
            ServiceOptionItem("Phân chia & sắp xếp hộp thuốc tuần", "Chia liều sáng - trưa - chiều - tối theo đơn bác sĩ", 170_000L),
            ServiceOptionItem("Hỗ trợ uống thuốc & theo dõi phản ứng", "Kiểm tra đúng liều, đúng giờ và ghi nhận tác dụng phụ", 200_000L),
            ServiceOptionItem("Nhắc & kiểm tra tuân thủ thuốc theo tuần", "Theo dõi lịch dùng thuốc hằng ngày cho người lớn tuổi", 450_000L)
        )
        // 9. Dinh dưỡng & bữa ăn
        serviceName.contains("dinh dưỡng", ignoreCase = true) -> listOf(
            ServiceOptionItem("Chuẩn bị bữa ăn bệnh lý tại nhà", "Nấu cháo, súp, thực đơn ít muối/đường theo thể trạng", 240_000L),
            ServiceOptionItem("Hỗ trợ cho ăn & bổ sung dinh dưỡng", "Hỗ trợ người ăn uống khó khăn, theo dõi lượng ăn", 220_000L),
            ServiceOptionItem("Gói bữa ăn & chăm sóc dinh dưỡng theo ngày", "Chuẩn bị 2 bữa chính + bữa phụ phù hợp bệnh lý", 420_000L)
        )
        // 10. Hỗ trợ khẩn cấp
        serviceName.contains("khẩn cấp", ignoreCase = true) -> listOf(
            ServiceOptionItem("Hỗ trợ nhân sự y tế nhanh trong 60 phút", "Điều phối điều dưỡng/nhân viên đến hỗ trợ gấp tại nhà", 450_000L),
            ServiceOptionItem("Trực theo dõi sát ban đêm (8h)", "Theo dõi liên tục tình trạng người bệnh qua đêm", 650_000L),
            ServiceOptionItem("Hỗ trợ chuyển viện & bàn giao hồ sơ", "Chuẩn bị giấy tờ, theo dõi chỉ số trước khi nhập viện", 500_000L)
        )
        else -> listOf(
            ServiceOptionItem("Gói cơ bản theo buổi", "Nhân sự đến hỗ trợ trực tiếp tại nhà", 250_000L),
            ServiceOptionItem("Gói nâng cao theo lịch", "Linh hoạt sắp xếp thời gian theo nhu cầu", 450_000L)
        )
    }
}

fun suggestedCaregiversForService(
    serviceName: String,
    allCaregivers: List<CaregiverOption>
): List<CaregiverOption> {
    val keyword = when {
        serviceName.contains("vật lý trị liệu", ignoreCase = true) -> "vật lý trị liệu"
        serviceName.contains("điều dưỡng", ignoreCase = true) -> "điều dưỡng"
        serviceName.contains("cao tuổi", ignoreCase = true) -> "người cao tuổi"
        else -> null
    } ?: return allCaregivers

    val matched = allCaregivers.filter {
        it.specialty?.contains(keyword, ignoreCase = true) == true
    }
    val others = allCaregivers.filterNot { it in matched }
    return matched + others
}