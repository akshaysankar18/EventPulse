package com.eventpulse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class FaqItem {
    @Column(nullable = false, length = 300)
    private String question;

    @Column(nullable = false, length = 1000)
    private String answer;

    public FaqItem() {}

    public FaqItem(String question, String answer) {
        this.question = question;
        this.answer = answer;
    }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
}
