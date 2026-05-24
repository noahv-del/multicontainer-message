package infra3.containerapp.controller;

import infra3.containerapp.model.Message;
import infra3.containerapp.repository.MessageRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class MessageController {

    private final MessageRepository repository;

    public MessageController(MessageRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/messages")
    public String getAllMessages(Model model) {
        model.addAttribute("messages", repository.findAll());
        return "messages";
    }

    @GetMapping("/messages/list")
    public String getMessageList(Model model) {
        model.addAttribute("messages", repository.findAll());
        return "messages :: messageList";
    }

    @PostMapping("/messages")
    public String createMessage(@RequestParam String content, Model model,
                               @RequestHeader(value = "HX-Request", required = false) String hxRequest) {
        repository.save(new Message(content));
        if (hxRequest != null) {
            model.addAttribute("messages", repository.findAll());
            return "messages :: messageList";
        }
        return "redirect:/api/messages";
    }

    @GetMapping("/health")
    public String health(Model model) {
        model.addAttribute("status", "OK");
        return "health";
    }
}
