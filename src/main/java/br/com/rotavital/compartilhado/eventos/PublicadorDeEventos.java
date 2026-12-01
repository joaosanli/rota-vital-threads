package br.com.rotavital.compartilhado.eventos;

/**
 * Porta de saida usada pelos casos de uso para publicar eventos de dominio. A
 * implementacao (Spring ApplicationEventPublisher) fica em {@code configuracao}.
 */
@FunctionalInterface
public interface PublicadorDeEventos {
    void publicar(EventoDeDominio evento);
}
