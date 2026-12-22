package com.linkpulse;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String,String>> status(ResponseStatusException e){
        ResponseEntity.BodyBuilder response=ResponseEntity.status(e.getStatusCode());
        if(e.getStatusCode().value()==429)response.header("Retry-After","60");
        return response.cacheControl(CacheControl.noStore()).body(Map.of("message",e.getReason()==null?"Request failed":e.getReason()));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String,String>> validation(MethodArgumentNotValidException e){
        var error=e.getBindingResult().getFieldErrors().stream().findFirst();
        String message=error.map(f->f.getField()+": "+f.getDefaultMessage()).orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("message",message));
    }
}
