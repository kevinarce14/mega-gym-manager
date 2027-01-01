package com.megagym.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.user.AppUser;
import com.megagym.user.UserRepository;

/** Busca a qué usuario del sistema le corresponde una cuenta de Google. */
@Service
public class GoogleAccountService {

    private static final Logger log = LoggerFactory.getLogger(GoogleAccountService.class);

    private final UserRepository repository;

    public GoogleAccountService(UserRepository repository) {
        this.repository = repository;
    }

    /**
     * La primera vez se reconoce a la persona por el email y se guarda el id de su cuenta. Desde ahí
     * manda el id: si ese email pasara a ser de otra persona, no podría entrar.
     */
    @Transactional
    public AppUser findAllowedUser(GoogleAccount account) {
        AppUser user = repository.findByGoogleSub(account.sub())
                .or(() -> repository.findByEmail(account.email()).filter(found -> found.getGoogleSub() == null))
                .orElseThrow(GoogleAccountNotAllowedException::notRegistered);
        if (!user.isActive()) {
            throw user.isPending() ? GoogleAccountNotAllowedException.pending()
                    : GoogleAccountNotAllowedException.notRegistered();
        }

        if (user.getGoogleSub() == null) {
            user.linkGoogleAccount(account.sub());
            log.info("El usuario \"{}\" vinculó su cuenta de Google.", user.getUsername());
        }
        return user;
    }
}
