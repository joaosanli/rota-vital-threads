# language: pt
Funcionalidade: Acompanhar a requisição pela alocação
  Como hospital solicitante,
  quero que a minha requisição reflita o resultado da alocação,
  para saber se serei atendido sem consultar outro sistema.

  Cenário: Requisição atendida quando a alocação é confirmada
    Dado que o hospital H-09 registrou uma requisição URGENTE de 10 unidades do insumo I-01
    Quando a alocação dessa requisição for iniciada e confirmada
    Então a requisição deve ficar ATENDIDA
    E o fornecedor da requisição deve ser H-03
    E o saldo de I-01 em H-03 deve ser 20
    E deve existir um plano de transferência PREPARADO para H-03

  Cenário: Requisição sem fornecedor quando nenhuma oferta é suficiente
    Dado que o hospital H-09 registrou uma requisição ROTINA de 50 unidades do insumo I-01
    Quando a alocação dessa requisição for iniciada e confirmada
    Então a requisição deve ficar SEM_FORNECEDOR
    E o saldo de I-01 em H-03 deve ser 30

  Cenário: Requisição cancelada não pode ser alocada
    Dado que o hospital H-09 registrou uma requisição ROTINA de 5 unidades do insumo I-01
    E que a requisição foi cancelada
    Quando a alocação dessa requisição for iniciada
    Então a alocação deve ser recusada
    E a requisição deve ficar CANCELADA
