package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;

record Candidate(Prompt prompt, Model model, double score) implements Comparable<Candidate> {
    @Override
    public int compareTo(Candidate o) {
        int sortByScore = Double.compare(o.score, this.score);
        if (sortByScore != 0) {
            return sortByScore;
        }

        int sortByPromptId = this.prompt.id().compareTo(o.prompt.id());
        if (sortByPromptId != 0) {
            return sortByPromptId;
        }

        return this.model.id().compareTo(o.model.id());
    }
}
