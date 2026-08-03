package com.hrm.api.controller;

import com.hrm.api.model.Employee;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/employees")
public class EmployeeController {

    // GET /api/v1/employees - tra ve danh sach 3 nhan vien fix cung
    @GetMapping
    public List<Employee> getAllEmployees() {
        return List.of(
                new Employee(1L, "Nguyen Van A", 15000000.0),
                new Employee(2L, "Tran Thi B", 18000000.0),
                new Employee(3L, "Le Van C", 20000000.0)
        );
    }
}
