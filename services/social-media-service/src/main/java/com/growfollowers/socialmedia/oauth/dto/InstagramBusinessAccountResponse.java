package com.growfollowers.socialmedia.oauth.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class InstagramBusinessAccountResponse {

    private List<InstagramAccount> data;
    private Paging paging;

    public InstagramBusinessAccountResponse() {
    }

    public List<InstagramAccount> getData() {
        return data;
    }

    public void setData(List<InstagramAccount> data) {
        this.data = data;
    }

    public Paging getPaging() {
        return paging;
    }

    public void setPaging(Paging paging) {
        this.paging = paging;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InstagramAccount {

        private String id;
        private String username;

        public InstagramAccount() {
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Paging {

        private Cursors cursors;
        private String next;

        public Paging() {
        }

        public Cursors getCursors() {
            return cursors;
        }

        public void setCursors(Cursors cursors) {
            this.cursors = cursors;
        }

        public String getNext() {
            return next;
        }

        public void setNext(String next) {
            this.next = next;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Cursors {

        private String before;
        private String after;

        public Cursors() {
        }

        public String getBefore() {
            return before;
        }

        public void setBefore(String before) {
            this.before = before;
        }

        public String getAfter() {
            return after;
        }

        public void setAfter(String after) {
            this.after = after;
        }
    }
}
