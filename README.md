# Central Multimídia Offline — Android 4.4.4

Projeto inicial nativo em Java, com `minSdkVersion 19` (Android 4.4 / KitKat), interface horizontal em tema escuro e navegação local sem internet.

## Telas
- **Painel (MainActivity):** relógio, atalhos grandes (Música, Vídeo/VLC, Navegação, Arquivos, Aplicativos, Ajustes) e barra "tocando agora". Segure Vídeo ou Navegação para trocar o app. Também pode ser definido como tela inicial (launcher).
- **Player (PlayerActivity + MusicService):** busca músicas no armazenamento interno, cartão SD e USB, com capa, barra de progresso, anterior/próxima, aleatório e playlist. Continua tocando em segundo plano enquanto você usa a navegação.
- **Arquivos (FilesActivity):** gerenciador de arquivos original.

## Recursos do gerenciador de arquivos
- Navegação por pastas do armazenamento compartilhado.
- Pastas aparecem antes dos arquivos.
- Identificação básica de áudio, vídeo, imagens e documentos.
- Abre arquivos usando os aplicativos já instalados no aparelho.
- Ação Início, Voltar e Atualizar.
- Pressionar e segurar um item mostra opções e informações.
- Não usa conta, servidor, anúncios ou conexão com internet.

## Como gerar o APK
1. Abra a pasta do projeto no Android Studio.
2. Use JDK 8 e uma versão do Android Gradle Plugin compatível com 3.5.4.
3. Instale Android SDK Platform 28 e Build Tools 28.0.3.
4. Aguarde a sincronização do Gradle.
5. Use **Build > Build APK(s)**.
6. O APK será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## Observações importantes
- O app solicita permissão de armazenamento quando instalado/aberto, conforme a versão do Android.
- Android 4.4.4 não oferece acesso irrestrito a todos os diretórios privados de outros aplicativos. Esta versão navega pelo armazenamento compartilhado acessível ao usuário.
- A abertura de mídia depende de um player/visualizador instalado no aparelho.
- Esta entrega contém o código-fonte; o APK não foi compilado neste ambiente.

## Próximas melhorias possíveis
Pesquisa, copiar/mover/renomear/excluir, favoritos, miniaturas, player de áudio integrado, seleção múltipla e suporte a cartão SD/USB conforme o aparelho.
