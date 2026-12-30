package com.jobtrackpro.service;

import java.util.List;

import com.jobtrackpro.model.InterviewRound;

/** Every method takes the current user's id and checks that the parent job is theirs. */
public interface InterviewRoundService {
    InterviewRound addRound(Long jobId, InterviewRound round, Long userId);
    List<InterviewRound> getRoundByJobId(Long jobId, Long userId);
    void deleteRound(Long roundId, Long userId);
}
