package com.innovation.lombokprg.dto;

import lombok.Data;

@Data
public class VideoSignal {

    private String roomId;

    /*
     * OFFER
     * ANSWER
     * ICE
     * JOIN
     * LEAVE
     */
    private String type;

    private String sender;

    private Object data;
}