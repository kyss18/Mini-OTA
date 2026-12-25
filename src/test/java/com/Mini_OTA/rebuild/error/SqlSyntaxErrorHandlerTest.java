package com.Mini_OTA.rebuild.error;

import org.junit.jupiter.api.Test;
import org.springframework.dao.InvalidDataAccessResourceUsageException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLSyntaxErrorException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SqlSyntaxErrorHandlerTest {
    @RestController
    static class FailingController {
        // Same nesting as a repository call: Spring exception -> (Hibernate) -> SQLSyntaxErrorException.
        @GetMapping("/fail")
        String fail() {
            throw new InvalidDataAccessResourceUsageException("could not execute [select * from rooms]",
                    new RuntimeException("JDBC exception", new SQLSyntaxErrorException("Table 'mini_ota.rooms' doesn't exist")));
        }
    }

    @Test
    void wrappedSqlSyntaxError_returns500NoData_withoutLeakingSql() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new FailingController())
                .setControllerAdvice(new Global_exception()).build();
        mvc.perform(get("/fail"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.statuscode").value(500))
                .andExpect(jsonPath("$.error").value("No data"))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(content().string(not(containsString("rooms"))));
    }
}
