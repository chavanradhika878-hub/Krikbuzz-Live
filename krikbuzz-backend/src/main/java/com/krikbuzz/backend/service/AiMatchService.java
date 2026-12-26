package com.krikbuzz.backend.service;

import java.util.Locale;

import org.springframework.stereotype.Service;

import com.krikbuzz.backend.dto.ScoreboardResponse;

@Service
public class AiMatchService {
    private final ScoreboardService scoreboardService;
    private final GeminiAiService geminiAiService;

    public AiMatchService(
            ScoreboardService scoreboardService,
            GeminiAiService geminiAiService) {
        this.scoreboardService = scoreboardService;
        this.geminiAiService = geminiAiService;
    }

    public String ask(String matchId, String question) {
        ScoreboardResponse score;
        try {
            score = scoreboardService.calculate(matchId);
        } catch (Exception exception) {
            return "I could not verify that match.";
        }

        String normalized = question.toLowerCase(Locale.ROOT);
        String verifiedFacts;
        if (normalized.contains("score") || normalized.contains("runs") && normalized.contains("required")) {
            verifiedFacts = "Verified: " + score.battingTeam() + " is batting at "
                + score.runs() + "/" + score.wickets() + " after "
                + score.oversDisplay() + " overs.";
            if (score.target() != null) {
                verifiedFacts += " The target is " + score.target()
                    + " and " + score.runsRequired() + " runs are required.";
            }
        } else if (normalized.contains("over") || normalized.contains("ball")) {
            verifiedFacts = "Verified: " + score.oversDisplay()
                + " overs have been completed, with " + score.ballsRemaining()
                + " balls remaining.";
        } else if (normalized.contains("run rate") || normalized.contains("rr")) {
            verifiedFacts = "Verified: the current run rate is " + score.runRate() + ".";
        } else if (normalized.contains("batting")) {
            verifiedFacts = "Verified: " + score.battingTeam() + " is batting.";
        } else if (normalized.contains("bowling")) {
            verifiedFacts = "Verified: " + score.bowlingTeam() + " is bowling.";
        } else if (normalized.contains("required") || normalized.contains("target")) {
            if (score.target() == null) {
                verifiedFacts = "Verified: no chase target is available in the first innings.";
            } else {
                verifiedFacts = "Verified: " + score.runsRequired()
                    + " runs are required with target " + score.target() + ".";
            }
        } else {
            return "I can only answer verified match facts such as the score, overs, run rate, batting team, bowling team, or runs required.";
        }

        String llmAnswer = geminiAiService.explainVerifiedFacts(question, verifiedFacts);
        if (llmAnswer != null && answerOnlyUsesVerifiedFacts(llmAnswer, verifiedFacts)) {
            return llmAnswer.trim();
        }
        return verifiedFacts;
    }

    private boolean answerOnlyUsesVerifiedFacts(String answer, String facts) {
        if (answer.length() > 500) {
            return false;
        }
        java.util.regex.Pattern numbers = java.util.regex.Pattern.compile("\\d+(?:\\.\\d+)?");
        java.util.regex.Matcher factNumbers = numbers.matcher(facts);
        java.util.regex.Matcher answerNumbers = numbers.matcher(answer);
        java.util.Set<String> allowed = new java.util.HashSet<>();
        while (factNumbers.find()) {
            allowed.add(factNumbers.group());
        }
        while (answerNumbers.find()) {
            if (!allowed.contains(answerNumbers.group())) {
                return false;
            }
        }
        return true;
    }
}
