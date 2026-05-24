package infra3.containerapp;

import infra3.containerapp.model.Message;
import infra3.containerapp.repository.MessageRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final MessageRepository repository;

    public DataSeeder(MessageRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.save(new Message("Welcome to the nv Project!"));
        repository.save(new Message("This message is stored in PostgreSQL."));
        repository.save(new Message("Try posting your own message using the form above."));
    }
}
