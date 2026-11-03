package it.valleverde.scaffale.member;

import it.valleverde.scaffale.web.ConflictException;
import it.valleverde.scaffale.web.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
class MemberController {

    private final MemberRepository members;
    private final Clock clock;

    MemberController(MemberRepository members, Clock clock) {
        this.members = members;
        this.clock = clock;
    }

    @GetMapping("/{cardNumber}")
    Member find(@PathVariable String cardNumber) {
        return members.find(cardNumber)
                .orElseThrow(() -> new NotFoundException("Nessun iscritto con la tessera " + cardNumber));
    }

    // La tessera la stampa il banco dei prestiti: il numero arriva con la richiesta.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Member register(@Valid @RequestBody NewMember request) {
        if (members.find(request.cardNumber()).isPresent()) {
            throw new ConflictException("La tessera " + request.cardNumber() + " è già di un altro iscritto");
        }
        Member member = new Member(
                request.cardNumber(), request.firstName(), request.lastName(), request.email(), LocalDate.now(clock));
        members.insert(member);
        return member;
    }

    record NewMember(
            @NotBlank(message = "Manca il numero della tessera") String cardNumber,
            @NotBlank(message = "Manca il nome") String firstName,
            @NotBlank(message = "Manca il cognome") String lastName,
            @Email(message = "L'indirizzo email non è valido") String email) {}
}
