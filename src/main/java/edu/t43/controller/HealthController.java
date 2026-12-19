package edu.t43.controller;

import edu.t43.common.Result;
import edu.t43.vo.HealthVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    @GetMapping("/api/health")
    public Result<HealthVO> health() {
        return Result.ok(new HealthVO("UP"));
    }
}
