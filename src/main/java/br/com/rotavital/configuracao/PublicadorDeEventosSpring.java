package br.com.rotavital.configuracao;

import br.com.rotavital.compartilhado.eventos.EventoDeDominio;
import br.com.rotavital.compartilhado.eventos.PublicadorDeEventos;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Adaptador da porta {@link PublicadorDeEventos} para o barramento em memoria do Spring
 * ({@link ApplicationEventPublisher}). Os ouvintes usam {@code @EventListener}. Trocar por
 * uma fila (ex.: RabbitMQ) nao muda dominio nem casos de uso.
 */
@Component
public class PublicadorDeEventosSpring implements PublicadorDeEventos {

    private final ApplicationEventPublisher spring;

    public PublicadorDeEventosSpring(ApplicationEventPublisher spring) {
        this.spring = spring;
    }

    @Override
    public void publicar(EventoDeDominio evento) {
        spring.publishEvent(evento);
    }
}
