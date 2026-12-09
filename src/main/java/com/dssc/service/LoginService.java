package com.dssc.service;


import com.dssc.model.User;

public interface LoginService {

    User login(String identifier, String password);
}

