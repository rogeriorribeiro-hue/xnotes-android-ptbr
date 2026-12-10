<p align="center">
  <img src="docs/br-notes-icon.png" width="150" alt="Ícone do Br Notes: um caderno aberto com uma caneta sobre fundo azul-marinho" />
</p>

<h1 align="center">Br Notes</h1>

<p align="center">
  Versão aprimorada para português do Brasil do <a href="https://github.com/shardulvs/xnotes-android">xnotes</a>,<br />
  um caderno de anotações e desenhos à mão livre para Android, feito para caneta stylus.
</p>

<p align="center">
  <a href="https://github.com/rogeriorribeiro-hue/xnotes-android-ptbr/releases/latest/download/br-notes.apk"><img src="https://img.shields.io/badge/Baixar%20o%20Br%20Notes-APK-2ea44f?style=for-the-badge&logo=android&logoColor=white" alt="Baixar o APK do Br Notes" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3ddc84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0 ou superior" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-orange?style=flat-square" alt="Licença MIT" /></a>
</p>

<p align="center">
  <a href="docs/screenshots/br-notes-editor.jpg"><img src="docs/screenshots/br-notes-editor.jpg" width="31%" alt="Editor do Br Notes com uma lei anotada à mão, com grifos e marca-texto" /></a>
  <a href="docs/screenshots/br-notes-explorer.jpg"><img src="docs/screenshots/br-notes-explorer.jpg" width="31%" alt="Explorador de arquivos do Br Notes com a interface em português do Brasil, mostrando as pastas Doutrinas e Vade Mecum" /></a>
  <a href="docs/screenshots/br-notes-preferences.jpg"><img src="docs/screenshots/br-notes-preferences.jpg" width="31%" alt="Preferências do Br Notes com personalização da barra de ferramentas e backup no Google Drive" /></a>
  <br />
  <em>O editor com marcações, o explorador de arquivos e as preferências, tudo em português do Brasil</em>
</p>

---

## Funcionalidades

- **Tinta com sensação de caneta real:** sensível à pressão e com baixa latência, com canetas e marca-textos.
- **Brilho neon:** faça qualquer caneta produzir um efeito luminoso.
- **Tinta que desaparece:** a tinta some gradualmente sozinha, ideal para ensinar e fazer apresentações.
- **Fita adesiva:** cubra respostas com fita e toque nela para removê-la, permitindo testar seus conhecimentos.
- **Ajuste automático de formas:** desenhe uma forma à mão livre, mantenha pressionado e ela será convertida em uma forma geométrica perfeita.
- **Nitidez em qualquer nível de zoom:** os traços e PDFs permanecem nítidos independentemente do quanto você amplie a imagem.
- **Cadernos e tela infinita:** utilize páginas quando quiser organização ou um espaço ilimitado quando preferir liberdade.
- **Layouts de livros:** páginas simples, duplas ou de capa, com rolagem contínua ou virada de páginas.
- **Importação de PDF e .sdocx:** importe qualquer PDF ou notas do Samsung Notes (.sdocx), preservando páginas, PDFs embutidos e marcações, e escreva livremente sobre elas.
- **Importação de PDF:** importe qualquer PDF e escreva livremente sobre ele.
- **Espaço para anotações laterais:** amplie as margens de um PDF em qualquer extremidade e faça anotações ao lado.
- **Inserção de espaço:** arraste em qualquer ponto da página para criar espaço adicional, inclusive no meio de um PDF.
- **Marcações de texto em PDF:** destaque, sublinhe e risque textos, adicione comentários e faça pesquisas.
- **Filtros de cores para PDF:** inversão de cores, sépia, contraste, brilho, multiplicação e sobreposição.
- **Imagens preservadas:** ao aplicar filtros em um PDF, suas fotografias e imagens mantêm as cores originais.
- **Modos escuro e OLED:** maior conforto visual à noite, com preto verdadeiro em telas OLED.
- **Exportação real de PDF:** saída vetorial nítida, com textos selecionáveis, links e marcadores.
- **Markdown:** escreva em Markdown e veja o texto formatado automaticamente enquanto digita.
- **Anotações digitadas:** tabelas, equações em LaTeX e realce de sintaxe de código diretamente na página.
- **Gravação de áudio:** grave uma aula enquanto escreve e reproduza seus traços sincronizados com a gravação.
- **Mais de 20 modelos de página:** Cornell, planejadores, pautas musicais, modelos isométricos e muito mais.
- **Temas ilimitados:** escolha qualquer cor de destaque, oito estilos para cada cor, combinações de duas tonalidades e Material You.
- **Personalização completa:** reorganize a barra de ferramentas, deixe-a flutuante ou fixe-a em qualquer borda da tela e escolha seu tamanho.
- **Visualização dividida:** abra duas anotações lado a lado.
- **Explorador de arquivos completo:** visualizações em grade, galeria, lista, colunas e linha do tempo, com diversas opções de personalização.
- **Suas anotações, suas pastas:** as anotações são salvas como arquivos em uma pasta escolhida por você, em vez de ficarem presas ao banco de dados de um aplicativo. Assim, você mantém o controle total sobre seus arquivos.
- **Compatibilidade com canetas stylus:** funciona com a S Pen e muitas outras canetas.
- **Sempre editável:** nada é convertido em uma imagem estática. Cada traço pode ser movido, ter seu estilo alterado ou ser apagado posteriormente.
- **Backup no Google Drive:** envie suas notas e configurações para o seu próprio Drive e restaure quando precisar ([como funciona](#backup-no-google-drive)).
- **Privacidade:** código aberto, sem necessidade de conta, sem anúncios, sem rastreamento. A internet é usada apenas pelo backup no Google Drive, que fica desligado até você conectar sua conta.

## Backup no Google Drive

O Br Notes copia as suas notas e configurações para a pasta `Br Notes Backup` da sua própria conta do Google Drive.

- Envio automático uma vez por dia no Wi-Fi, ou na hora pelo botão **Fazer backup agora**.
- Só os arquivos novos ou alterados são enviados, mantendo as suas subpastas. Nada é apagado no Drive.
- Cada instalação tem a própria pasta, então um aparelho novo não sobrescreve o backup do antigo.
- A restauração nunca sobrescreve um arquivo que já existe.
- O app só enxerga no Drive os arquivos que ele mesmo criou (permissão `drive.file`).

Para usar: **Preferências → Backup no Google Drive → Conectar Google Drive**. Requer os serviços do Google Play.

> Quem compilar o próprio APK precisa ativar a Google Drive API num projeto do Google Cloud e criar um cliente OAuth do tipo Android com o pacote e o SHA-1 da sua chave.

## Canetas stylus

Estas são as canetas cujos usuários relataram problemas e para as quais foi adicionada compatibilidade. A lista não é completa: o Br Notes também funciona com muitas outras canetas.

O comportamento do botão de uma caneta depende das informações que ela envia ao Android:

- **Pressionar e segurar:** mantenha o botão pressionado para alternar temporariamente para uma ferramenta (borracha ou movimentação da tela) enquanto escreve ou enquanto a caneta está próxima da tela, caso a opção "Ativar durante a aproximação" esteja habilitada.
- **Clique:** um clique executa uma ação (alternar para a borracha ou desfazer).

| Caneta | Botão | O que pode ser configurado |
|---|---|---|
| Samsung S Pen | Pressionar e segurar | Uma ferramenta enquanto o botão estiver pressionado |
| OnePlus Stylo | Pressionar e segurar e clicar | Uma ferramenta enquanto pressionado e uma ação ao clicar |
| Xiaomi Focus Pen Pro | Pinçar, como pressionar e segurar ou clicar | Uma ferramenta enquanto estiver pinçando e uma ação ao pinçar rapidamente. Toque duplo e movimentos deslizantes exigem o software próprio da Xiaomi ([#378](https://github.com/shardulvs/xnotes-android/issues/378)). |
| Redmi Smart Pen | Dois botões, clique | Uma ação para cada botão |
| Positivo Vision Pen | Dois botões, pressionar e segurar | Uma ferramenta para cada botão |
| Honor Magic-Pencil 4s | Clique | Uma ação ao clicar |
| Huawei M-Pencil 3 | Toque duplo no corpo da caneta | Uma ação ao tocar duas vezes |
| Lenovo Tab Pen Plus | Clique | Uma ação ao clicar |

Todas essas configurações podem ser ajustadas em **Preferências**, na seção **Entrada**.

Se sua caneta não estiver listada acima e o botão não funcionar, instale o [Stylus Diagnostics](https://github.com/shardulvs/stylus-diagnostics/releases), faça uma gravação pressionando o botão e anexe o relatório a uma nova solicitação de suporte.

Se o Android transmitir o comando do botão para os aplicativos, geralmente será possível adicionar suporte.

## Download

<p align="center">
  <a href="https://github.com/rogeriorribeiro-hue/xnotes-android-ptbr/releases/latest/download/br-notes.apk">
    <img src="https://img.shields.io/badge/%F0%9F%93%A5%20Baixar%20o%20Br%20Notes-APK-2ea44f?style=for-the-badge&logo=android&logoColor=white" alt="Baixar o APK do Br Notes" />
  </a>
</p>
O APK é compilado e assinado automaticamente pelo GitHub Actions a cada atualização do repositório e fica disponível na página de releases do GitHub, com fluxo de compilação e assinatura de release configurado no projeto.

- Requer **Android 8.0 (Oreo)** ou superior.
- Para instalar, transfira o br-notes.apk e permita a instalação de aplicações de fontes desconhecidas quando o Android solicitar.
- As compilações são geradas e assinadas pelo workflow do repositório, pelo que as atualizações do Br Notes podem ser instaladas por cima das anteriores.

## Créditos

O Br Notes é um fork do [xnotes](https://github.com/shardulvs/xnotes-android), criado por Shardul Vikram Singh, e mantém o código aberto sob a [licença MIT](LICENSE). Esta versão reúne a tradução para português do Brasil, o suporte à importação de notas .sdocx e ajustes de identidade visual e ícone do aplicativo, distribuída pelo GitHub.
