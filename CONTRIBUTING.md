# **Como contribuir para o Br Notes**

Agradecemos por dedicar seu tempo a melhorar o xnotes.

As regras abaixo se aplicam a todas as solicitações de pull request (PR). Uma PR mal preparada pode levar mais tempo para ser analisada do que levaria para escrever a alteração do zero. Por isso, solicitações que não seguirem estas regras poderão ser encerradas sem análise.

## **Código gerado por IA**

É permitido utilizar ferramentas de inteligência artificial para escrever código. No entanto, código gerado por IA que não tenha sido revisado não será aceito.

- O colaborador deve compreender cada linha da solicitação de pull request e ser capaz de explicar qualquer parte do código, caso seja solicitado.
- Um pequeno número de pull requests bem compreendidas é muito mais útil do que um grande número de contribuições não revisadas, cuja análise ficaria inteiramente a cargo do mantenedor.
- A descrição de cada pull request deve incluir uma seção intitulada **Uso de IA (AI usage)**, informando os modelos e o ambiente utilizados (por exemplo, "Claude Opus 5.5 no Claude Code" ou "Gemini no Cursor"), ou declarando que nenhuma ferramenta de IA foi utilizada.

## **Testes**

Toda solicitação de pull request deve informar:

- Modelo do dispositivo utilizado nos testes;
- Versão do Android;
- Caneta stylus utilizada nos testes.

## **Capturas de tela e gravações**

Capturas de tela e gravações da tela não são obrigatórias, mas são esperadas sempre que facilitarem a análise das alterações:

- **Captura de tela:** sempre que uma imagem demonstrar a alteração mais rapidamente do que uma descrição textual.
- **Gravação de tela:** sempre que o movimento ou a interação forem relevantes.
- **Gravações de antes e depois:** sempre que a alteração modificar um comportamento já existente.

## **Correções de bugs e alterações na interface**

Correções de bugs são sempre bem-vindas.

O mantenedor é criterioso em relação ao design do aplicativo. Pull requests que alterem significativamente a interface do usuário (UI) são bem-vindas, mas somente serão incorporadas se o mantenedor estiver satisfeito com o design. Essas solicitações também poderão permanecer por bastante tempo sem serem analisadas.

## **Commits**

As mensagens de commit devem seguir o padrão utilizado no histórico existente do projeto:

- O título deve ser uma frase no imperativo, sem prefixos de tipo, como `feat(toolbar):`, e sem ponto final.
- As linhas devem ter, no máximo, 72 caracteres.
- O corpo da mensagem deve explicar qual era o problema e por que a alteração o corrige.
- A atribuição de uso de IA deve constar exclusivamente na descrição do pull request. Os commits não devem conter identificações adicionais, como `Generated with ...` ou `Co-Authored-By` referente a uma IA.

**Exemplo:**

```
Reabra a camada do bloco de escrita após uma rotação

O buffer do bloco é ajustado à tela uma única vez, quando sua
camada e superfície são criadas. Após uma rotação, ele permanecia
na orientação anterior. Assim, os painéis que não conseguem
rotacionar uma camada por conta própria precisavam copiá-la a cada
atualização, fazendo com que a tinta apresentasse atrasos ou só
aparecesse após o usuário levantar a caneta.
```

## **Revisão e reconhecimento de autoria**

A análise das solicitações de pull request não é garantida. Qualquer PR poderá permanecer sem análise ou ser encerrada sem comentários detalhados. Isso não representa um julgamento sobre o esforço empregado na contribuição.

O mantenedor poderá realizar alterações diretamente em uma pull request, incorporá-la por meio de *squash* ou reimplementar a alteração e encerrar a solicitação original.

O reconhecimento da autoria será registrado exclusivamente no histórico de commits:

- **Se a maior parte do código contribuído for mantida:** os commits preservarão o colaborador como autor.
- **Se a alteração for reescrita:** o colaborador receberá o crédito por meio de uma identificação `Co-authored-by` no commit.

## **Licença**

Ao enviar uma solicitação de pull request, você concorda que sua contribuição seja licenciada sob os termos da Licença MIT.
