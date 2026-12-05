package br.com.fpagency.fptube.ui.legal

object LegalContent {
    const val CURRENT_LEGAL_VERSION = 1
    const val CONTACT_EMAIL = "suporte@fpagency.com.br"
    const val OWNER_NAME = "FPtube"

    val PRIVACY_POLICY = """
        # Política de Privacidade

        Última atualização: 22 de novembro de 2026

        Esta Política de Privacidade descreve como o **$OWNER_NAME** trata dados no âmbito deste aplicativo Android. Para questões de privacidade, entre em contato via $CONTACT_EMAIL.

        ## 1. Processamento Exclusivamente Local (Sem Telemetria em Nuvem)
        O $OWNER_NAME opera sob o princípio de privacidade por padrão. Nenhuma conta é exigida e **nenhuma telemetria, analytics ou log de erro é enviada automaticamente para servidores externos**.

        As seguintes informações são armazenadas exclusivamente no armazenamento privado do aplicativo no seu dispositivo:
        - **Banco de Dados de Downloads:** URLs informadas pelo usuário, metadados de mídia (título, duração, miniatura) e referência ao arquivo salvo.
        - **Preferências (DataStore):** Configurações de tema, idioma, limite de velocidade, qualidade e aceite legal.
        - **Logs Técnicos Locais:** Registros sanitizados (com remoção de URLs, IDs e parâmetros sensíveis) mantidos apenas no dispositivo para diagnóstico opcional pelo usuário.

        ## 2. Comunicações de Rede
        Para cumprir as solicitações feitas diretamente por você, o aplicativo realiza conexões HTTPS diretas apenas com:
        - **Plataforma de Origem da URL Informada:** Para obter metadados públicos e baixar os fluxos de mídia solicitados pelo usuário.
        - **Regras Declarativas (Opcional):** Caso um endpoint HTTPS oficial de manifesto JSON de compatibilidade esteja configurado, o app pode consultar parâmetros técnicos declarativos (como cabeçalhos HTTP e tamanhos de segmento), operando 100% offline por padrão e sem nunca baixar ou executar código remoto.

        ## 3. Permissões Android e Armazenamento
        - **INTERNET e ACCESS_NETWORK_STATE:** Necessárias para consultar metadados e baixar mídias via HTTPS.
        - **Armazenamento (Scoped Storage):** No Android 10+, o aplicativo utiliza `MediaStore` (`Movies/FPtube`, `Music/FPtube`, `Pictures/FPtube`, `Download/FPtube`) ou a pasta selecionada via SAF (`ACTION_OPEN_DOCUMENT_TREE`), **sem solicitar permissões invasivas de leitura/escrita de arquivos ou acesso amplo ao armazenamento**.
        - **Notificações (`POST_NOTIFICATIONS`):** Opcional e solicitada apenas no primeiro download para exibir progresso e conclusão.
        - **Serviço de Primeiro Plano (`dataSync`):** Garante a continuidade dos downloads iniciados pelo usuário.

        ## 4. Retenção e Controle de Dados
        Você tem controle total para limpar histórico de downloads, logs locais ou todos os dados do aplicativo a qualquer momento nas configurações do app ou do Android.

        ## 5. Contato
        Para dúvidas sobre privacidade: $CONTACT_EMAIL
    """.trimIndent()

    val COPYRIGHT_POLICY = """
        # Política de Direitos Autorais

        O **$OWNER_NAME** é uma ferramenta técnica de cliente para download e gerenciamento de mídia local.

        ## 1. Responsabilidade Integral do Usuário
        **O USUÁRIO É INTEGRALMENTE RESPONSÁVEL PELO CONTEÚDO QUE ACESSA, BAIXA, CONVERTE, ARMAZENA, UTILIZA OU COMPARTILHA ATRAVÉS DO APLICATIVO.**

        O aplicativo não deve ser interpretado ou utilizado como autorização para infringir direitos autorais, marcas registradas, direitos de imagem ou outros direitos de terceiros.

        ## 2. Direitos e Licenças
        - O $OWNER_NAME **NÃO** concede licença sobre conteúdo de terceiros.
        - O $OWNER_NAME **NÃO** transfere direitos autorais ao usuário.
        - O usuário deve possuir autorização, licença, domínio público ou outra base legal válida para obter e utilizar o conteúdo solicitado.

        ## 3. Cumprimento Legal e Termos das Plataformas
        O usuário é inteiramente responsável por cumprir a legislação aplicável e os **Termos de Serviço das plataformas de origem**.

        ## 4. Proteções Tecnológicas (DRM)
        O $OWNER_NAME utiliza motor nativo próprio em Kotlin puro para leitura de metadados públicos e fluxos acessíveis via HTTPS. O aplicativo não se destina a contornar medidas de proteção tecnológica (DRM) ou controles de acesso autenticados.

        ## 5. Notificações de Infração
        Titulares de direitos que identifiquem uso indevido da ferramenta podem entrar em contato através de: $CONTACT_EMAIL.
    """.trimIndent()

    val TERMS_OF_SERVICE = """
        # Termos de Serviço

        ## 1. Aceitação
        Ao utilizar o **$OWNER_NAME**, você concorda expressamente em cumprir estes Termos de Serviço e todas as leis locais aplicáveis.

        ## 2. Descrição do Serviço
        O $OWNER_NAME fornece uma interface local para download de mídia publicamente acessível para uso pessoal e legal.

        ## 3. Uso Proibido
        É proibido utilizar o aplicativo para:
        - Infringir direitos de propriedade intelectual ou direitos conexos.
        - Violar os Termos de Serviço das plataformas de origem.
        - Realizar distribuição comercial não autorizada de conteúdo protegido.

        ## 4. Isenção de Garantias (As-Is)
        O software é fornecido "como está", sem garantias de funcionamento ininterrupto ou compatibilidade contínua com plataformas de terceiros.

        ## 5. Limitação de Responsabilidade
        Na máxima extensão permitida por lei, os desenvolvedores do **$OWNER_NAME** não serão responsáveis por danos diretos ou indiretos decorrentes do uso do software ou da legalidade do conteúdo obtido pelo usuário.

        ## 6. Alterações
        Estes termos podem ser atualizados periodicamente, exigindo novo aceite quando houver alterações relevantes.
    """.trimIndent()

    val LEGAL_NOTICE = """
        # Aviso Legal

        ## 1. Independência
        O **$OWNER_NAME** é um projeto independente e **NÃO** possui afiliação, associação, patrocínio ou endosso de nenhuma plataforma de vídeo ou rede social.

        ## 2. Ausência de Hospedagem
        Este aplicativo **não hospeda, não indexa, não armazena em nuvem e não retransmite** conteúdo de mídia em servidores próprios. Todas as transferências ocorrem diretamente entre o dispositivo do usuário e os servidores públicos de origem.

        ## 3. Natureza da Ferramenta
        O $OWNER_NAME é uma interface técnica cliente em Kotlin puro que salva mídias compatíveis diretamente nas coleções gerenciadas do Android (`MediaStore`).

        ## 4. Responsabilidade sobre Downloads
        A legalidade de cada download realizado através do $OWNER_NAME é de inteira responsabilidade do usuário.
    """.trimIndent()
}
