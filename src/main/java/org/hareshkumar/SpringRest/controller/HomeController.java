package org.hareshkumar.SpringRest.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;



@RestController
public class HomeController {

    @GetMapping("/api/v1")
    public String demo(){
        return "Hello Haresh";
    }


}
