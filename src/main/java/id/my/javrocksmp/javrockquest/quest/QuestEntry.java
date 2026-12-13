package id.my.javrocksmp.javrockquest.quest;

import java.util.List;

public record QuestEntry(String question, List<String> answers) {
    public boolean matches(String input) {
        if (input == null) return false;
        String normalized = input.trim().toLowerCase();
        for (String ans : answers) {
            if (ans != null && ans.trim().toLowerCase().equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    public String primaryAnswer() {
        return answers.isEmpty() ? "" : answers.get(0);
    }
}
