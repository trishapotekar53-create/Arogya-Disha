package com.innovation.lombokprg.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import com.innovation.lombokprg.dto.VideoSignal;

@Controller
public class VideoSignalingController {

    @MessageMapping("/video.signal")
    @SendTo("/topic/video")
    public VideoSignal signal(
            VideoSignal signal) {

        return signal;
    }
}