package com.jobtrackpro.service.Impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.jobtrackpro.exception.ForbiddenException;
import com.jobtrackpro.exception.ResourceNotFoundException;
import com.jobtrackpro.model.InterviewRound;
import com.jobtrackpro.model.Job;
import com.jobtrackpro.repository.InterviewRoundRepository;
import com.jobtrackpro.service.InterviewRoundService;
import com.jobtrackpro.service.JobService;

@Service
public class InterviewroundServiceImpl implements InterviewRoundService {

    @Autowired
    private InterviewRoundRepository roundRepository;

    @Autowired
    private JobService jobService;

    @Override
    public InterviewRound addRound(Long jobId, InterviewRound round, Long userId) {
        Job job = jobService.getOwnedJob(jobId, userId);
        // Ignore any id sent by the client: save() with an existing id would overwrite that row
        round.setRoundId(null);
        round.setJob(job);
        return roundRepository.save(round);
    }

    @Override
    public List<InterviewRound> getRoundByJobId(Long jobId, Long userId) {
        jobService.getOwnedJob(jobId, userId);
        return roundRepository.findByJob_Id(jobId);
    }

    @Override
    public void deleteRound(Long roundId, Long userId) {
        InterviewRound round = roundRepository.findById(roundId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview round not found"));
        // A round has no owner of its own: it belongs to whoever owns its job
        Job job = round.getJob();
        if (job == null || job.getUser() == null || !job.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this interview round");
        }
        roundRepository.delete(round);
    }
}
