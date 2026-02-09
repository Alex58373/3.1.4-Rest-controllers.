package ru.kata.spring.boot_security.demo.dto;

import ru.kata.spring.boot_security.demo.model.User;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;
import java.util.stream.Collectors;

public class UserDTO {

    @NotBlank
    @Size(min = 3, max = 50)
    private String username;
    @Size(min = 4, max = 20)
    private String password;
    private String name;
    private Integer age;
    private String gender;
    private String work;
    private List<Long> roleIds; // Только ID ролей


    public UserDTO() {
    }

    public UserDTO(User user) {
        this.username = user.getUsername();
        this.name = user.getName();
        this.age = user.getAge();
        this.gender = user.getGender();
        this.work = user.getWork();

        if (user.getRoles() != null) {
            this.roleIds = user.getRoles().stream()
                    .map(role -> role.getId().longValue())
                    .collect(Collectors.toList());
        }
    }

    // Геттеры и сеттеры
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getWork() {
        return work;
    }

    public void setWork(String work) {
        this.work = work;
    }

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }
}

