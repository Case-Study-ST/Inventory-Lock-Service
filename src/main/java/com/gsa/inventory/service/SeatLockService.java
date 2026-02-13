package com.gsa.inventory.service;

import com.gsa.inventory.exception.SeatLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SeatLockService {

    private final StringRedisTemplate redisTemplate;

    private static final long TTL_SECONDS = 300;

    private static final DefaultRedisScript<Long> RESERVE_SCRIPT;
    private static final DefaultRedisScript<Long> RELEASE_SCRIPT;
    private static final DefaultRedisScript<Long> VALIDATE_SCRIPT;

    static {

        /*
         -----------------------------------------------------
           RESERVE SCRIPT
           - fail if ANY seat already locked
           - otherwise lock ALL seats with TTL
         -----------------------------------------------------
         */
        String reserveLua = """
        for i=1,#KEYS do
           if redis.call('exists', KEYS[i]) == 1 then
              return 0
           end
        end
        
        for i=1,#KEYS do
           redis.call('set', KEYS[i], ARGV[1], 'EX', ARGV[2])
        end
        
        return 1
        """;

        /*
         -----------------------------------------------------
           RELEASE SCRIPT (OWNERSHIP SAFE)
           - delete only seats owned by session
           - return number of seats released
         -----------------------------------------------------
         */
        String releaseLua = """
        local released = 0
        for i=1,#KEYS do
           if redis.call('get', KEYS[i]) == ARGV[1] then
              redis.call('del', KEYS[i])
              released = released + 1
           end
        end
        return released
        """;

        /*
         -----------------------------------------------------
           VALIDATE SCRIPT
           - ensure all seats belong to session
         -----------------------------------------------------
         */
        String validateLua = """
        for i=1,#KEYS do
           local val = redis.call('get', KEYS[i])
           if not val or val ~= ARGV[1] then
              return 0
           end
        end
        return 1
        """;

        RESERVE_SCRIPT = new DefaultRedisScript<>();
        RESERVE_SCRIPT.setScriptText(reserveLua);
        RESERVE_SCRIPT.setResultType(Long.class);

        RELEASE_SCRIPT = new DefaultRedisScript<>();
        RELEASE_SCRIPT.setScriptText(releaseLua);
        RELEASE_SCRIPT.setResultType(Long.class);

        VALIDATE_SCRIPT = new DefaultRedisScript<>();
        VALIDATE_SCRIPT.setScriptText(validateLua);
        VALIDATE_SCRIPT.setResultType(Long.class);
    }


    public void reserveSeats(Long showId,
                             List<Long> seatIds,
                             String sessionId) {

        validateSeatList(seatIds);

        List<String> keys = buildKeys(showId, seatIds);

        Long result = redisTemplate.execute(
                RESERVE_SCRIPT,
                keys,
                sessionId,
                Long.toString(TTL_SECONDS)
        );

        if (result == null || result == 0) {
            log.warn("Seat reservation failed for session {}", sessionId);
            throw new SeatLockException("One or more seats already reserved");
        }

        log.info("Successfully reserved {} seats for session {}",
                seatIds.size(), sessionId);
    }

    public void releaseSeats(Long showId,
                             List<Long> seatIds,
                             String sessionId) {

        validateSeatList(seatIds);

        List<String> keys = buildKeys(showId, seatIds);

        Long releasedCount = redisTemplate.execute(
                RELEASE_SCRIPT,
                keys,
                sessionId
        );

        log.info("Released {} seats for session {}",
                releasedCount, sessionId);
    }

    public void validateReservation(Long showId,
                                    List<Long> seatIds,
                                    String sessionId) {

        validateSeatList(seatIds);

        List<String> keys = buildKeys(showId, seatIds);

        Long result = redisTemplate.execute(
                VALIDATE_SCRIPT,
                keys,
                sessionId
        );

        if (result == null || result == 0) {
            log.warn("Seat validation failed for session {}", sessionId);
            throw new SeatLockException("Seat reservation expired or invalid");
        }

        log.info("Reservation validated for session {}", sessionId);
    }


    private List<String> buildKeys(Long showId, List<Long> seatIds) {

        List<String> keys = new ArrayList<>(seatIds.size());

        for (Long seatId : seatIds) {
            keys.add("seat_lock:" + showId + ":" + seatId);
        }

        return keys;
    }

    private void validateSeatList(List<Long> seatIds) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new SeatLockException("Seat list cannot be empty");
        }
    }
}
