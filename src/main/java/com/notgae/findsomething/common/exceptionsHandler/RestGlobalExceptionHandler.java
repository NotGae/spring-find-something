package com.notgae.findsomething.common.exceptionsHandler;

import com.notgae.findsomething.dtos.ErrorResponse;
import com.notgae.findsomething.exceptions.ErrorCode;
import com.notgae.findsomething.exceptions.PermissionDeniedException;
import com.notgae.findsomething.exceptions.ResourceNotFoundException;
import com.notgae.findsomething.s3.exceptions.PresignedUrlGenerationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.NoSuchElementException;

@RestControllerAdvice(annotations = RestController.class)
public class RestGlobalExceptionHandler {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    /* =======================
       404 NOT FOUND
    ======================= */
    @ExceptionHandler({
            UsernameNotFoundException.class,
            NoSuchElementException.class,
            ResourceNotFoundException.class
    })
    // ✅ BusinessException -> Exception 으로 변경하여 타입 충돌 해결
    public ResponseEntity<ErrorResponse> handleNotFound(Exception e) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(ErrorCode.NOT_FOUND, e.getMessage()));
    }

    /* =======================
       403 FORBIDDEN
    ======================= */
    @ExceptionHandler({AccessDeniedException.class, PermissionDeniedException.class})
    // ✅ 두 개의 예외를 묶어서 처리
    public ResponseEntity<ErrorResponse> handleForbidden(Exception e) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of(ErrorCode.PERMISSION_DENIED, e.getMessage()));
    }

    /* =======================
       400 BAD REQUEST
    ======================= */
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    // ✅ IllegalStateException 추가 (재고 부족 등 서비스 핵심 에러)
    public ResponseEntity<ErrorResponse> handleIllegalArgAndState(RuntimeException e) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(ErrorCode.INVALID_ARGUMENT, e.getMessage()));
    }

    // ✅ @Valid 유효성 검사 실패 처리 (컨트롤러에서 BindingResult 생략 가능)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationExceptions(MethodArgumentNotValidException e) {
        // 첫 번째 에러 메시지를 가져옴
        String errorMessage = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .reduce((msg1, msg2) -> msg1 + ", " + msg2)
                .orElse("유효성 검사 실패");
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(ErrorCode.INVALID_ARGUMENT, errorMessage));
    }

    /* =======================
       500 INTERNAL SERVER ERROR
    ======================= */
    @ExceptionHandler(PresignedUrlGenerationException.class)
    public ResponseEntity<ErrorResponse> handlePresignedUrlError(PresignedUrlGenerationException e) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(ErrorCode.PRESIGNED_URL_FAIL, null));
    }

    // ✅ 최후의 보루: 예상치 못한 모든 에러를 잡아 JSON으로 반환 (서버 에러 로깅 포함)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAllUncaughtException(Exception e) {
        logger.error("🚨 최상위 에러 핸들러 포착: ", e);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(ErrorCode.INTERNAL_ERROR, "서버 내부 오류가 발생했습니다."));
    }
}