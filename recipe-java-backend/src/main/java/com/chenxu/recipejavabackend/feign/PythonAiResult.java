package com.chenxu.recipejavabackend.feign;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PythonAiResult<T> {
    private int code;
    private String msg;
    private T data;

    public boolean isSuccess() {
        return code == 200;
    }

    public static <T> PythonAiResult<T> success(T data) {
        return new PythonAiResult<>(200, "success", data);
    }

    public static <T> PythonAiResult<T> error(String msg) {
        return new PythonAiResult<>(500, msg, null);
    }
}
