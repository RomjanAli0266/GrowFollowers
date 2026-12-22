
package com.growfollowers.socialmedia.oauth.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class InstagramBusinessContextResponse {

    @JsonProperty("client_business_id")
    private String clientBusinessId;

    public InstagramBusinessContextResponse() {
    }

    public String getClientBusinessId() {
        return clientBusinessId;
    }

    public void setClientBusinessId(String clientBusinessId) {
        this.clientBusinessId = clientBusinessId;
    }
}
