package com.nimesh.portfolio.exception;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class UploadErrors {
  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public String tooLarge(RedirectAttributes flash) {
    flash.addFlashAttribute("problem", "The file is too large. Maximum upload size is 5 MB.");
    return "redirect:/admin/files";
  }
}
