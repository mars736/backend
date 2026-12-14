package edu.t43.vo;

public class LoginVO {
    public String token;
    public UserVO user;

    public LoginVO() {
    }

    public LoginVO(String token, UserVO user) {
        this.token = token;
        this.user = user;
    }
}
