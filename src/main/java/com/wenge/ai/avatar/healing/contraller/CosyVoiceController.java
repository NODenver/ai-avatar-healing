package com.wenge.ai.avatar.healing.contraller;

import com.wenge.ai.avatar.healing.service.CosyVoiceService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 音色控制器
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 17:58
 **/
@RestController
@RequestMapping("/cosy/voice")
public class CosyVoiceController {

    @Resource
    private CosyVoiceService cosyVoiceService;

    @PostMapping("/create")
    public String create(String url) {
        cosyVoiceService.createVoice(url);
        return "创建成功";
    }

    @GetMapping("/list")
    public String list() {
        return cosyVoiceService.listVoice();
    }
}
