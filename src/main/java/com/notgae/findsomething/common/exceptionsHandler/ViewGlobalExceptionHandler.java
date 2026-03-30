package com.notgae.findsomething.common.exceptionsHandler;

import com.notgae.findsomething.exceptions.PermissionDeniedException;
import com.notgae.findsomething.exceptions.ResourceNotFoundException;
import com.notgae.findsomething.exceptions.ViewRedirectException;
import com.notgae.findsomething.member.exceptions.DuplicateMemberException;
import com.notgae.findsomething.utils.HttpHeaderUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice(annotations = Controller.class)
public class ViewGlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public String handleResourceNotFound(ResourceNotFoundException e,
                                         RedirectAttributes redirectAttributes,
                                         HttpServletRequest httpServletRequest) {

        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());

        String referer = httpServletRequest.getHeader("Referer");
        String currentUri = httpServletRequest.getRequestURI();

        if (referer != null && !referer.contains(currentUri)) {
            return "redirect:" + referer;
        }

        if (currentUri.startsWith("/post")) return "redirect:/post/list";
        if (currentUri.startsWith("/products")) return "redirect:/products/list";

        return "redirect:/";
    }

    // ✅ 화면단에서도 비즈니스 로직 에러(재고 부족 등) 발생 시 이전 페이지로 돌려보냄
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public String handleIllegalStateAndArgument(RuntimeException e,
                                                RedirectAttributes redirectAttributes,
                                                HttpServletRequest httpServletRequest) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:" + HttpHeaderUtils.getSafeReferer(httpServletRequest);
    }

    @ExceptionHandler(DuplicateMemberException.class)
    public String handleMemberDuplicate(DuplicateMemberException e,
                                        RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/register";
    }

    @ExceptionHandler(PermissionDeniedException.class)
    public String handlePermissionDenied(PermissionDeniedException e,
                                         RedirectAttributes redirectAttributes,
                                         HttpServletRequest httpServletRequest) {

        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:" + HttpHeaderUtils.getSafeReferer(httpServletRequest);
    }

    @ExceptionHandler(ViewRedirectException.class)
    public String handleViewRedirect(ViewRedirectException e,
                                     RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:" + e.getRedirectUrl();
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public String loginUsernameNotFoundHandler(UsernameNotFoundException e,
                                               RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/login";
    }
}