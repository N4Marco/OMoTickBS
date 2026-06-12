package com.n4marco.omotickbsserver.shared.util;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

public class NormalizeUtil {

    /**
     * Hàm map một Collection sang một List mới, an toàn với null.
     *
     * @param source Danh sách gốc (có thể null)
     * @param mapper Hàm chuyển đổi (ví dụ: Dto::from)
     * @param <T>    Kiểu dữ liệu của danh sách gốc (Entity)
     * @param <R>    Kiểu dữ liệu của danh sách đích (DTO)
     * @return Danh sách đích, hoặc List rỗng nếu source null/empty
     */
    public static <T, R> List<R> mapList(Collection<T> source, Function<T, R> mapper) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        return source.stream()
                .map(mapper)
                .toList();
    }
}
