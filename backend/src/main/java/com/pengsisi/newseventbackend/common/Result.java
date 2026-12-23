package com.pengsisi.newseventbackend.common;

import lombok.Data;

@Data
public class Result<T> {

    private Integer code;
    private String message;
    private T result;

    public static <T> Result<T> success() {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMessage("success");
        return r;
    }

    public static <T> Result<T> success(T result) {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMessage("success");
        r.setResult(result);
        return r;
    }

    public static <T> Result<T> fail(Integer code, String message) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMessage(message);
        return r;
    }

    public static <T> Result<T> fail(String message) {
        return fail(500, message);
    }
}