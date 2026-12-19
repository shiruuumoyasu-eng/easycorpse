# EasyCorpse

Addon do Corpse feito por **Shiruu** para criar, editar e gerenciar corpos no Minecraft.

## Instalação

Requer Minecraft **1.21.1**, Java **21**, NeoForge **21.1.1 ou superior da série 21.1** e [Corpse 1.21.1-1.1.21](https://modrinth.com/mod/corpse). Instale o EasyCorpse e o Corpse no servidor e em cada cliente.

## Comandos

Todos os comandos exigem permissão de operador nível 2. Argumentos entre `< >` são obrigatórios e entre `[ ]` são opcionais.

| Comando | O que faz |
| --- | --- |
| `/corpse create <nome> <saque> [segundos]` | Cria um corpo vazio. Use aspas em nomes com espaços. |
| `/corpse spawn <jogador> [saque] [segundos] [x y z]` | Copia a aparência e o inventário de um jogador online. Para informar coordenadas, inclua também o argumento de saque. |
| `/corpse edit [UUID]` | Edita o inventário principal, a armadura e a mão secundária. |
| `/corpse loot <true\|false> [UUID]` | Libera ou bloqueia o saque. Também aceita `/corpse loot <UUID> <true\|false>`. |
| `/corpse skin [UUID]` | Importa uma skin PNG de 64 × 64 pixels e até 24 KB. |
| `/corpse list <nick\|created> [página]` | Lista os corpos de um jogador ou todos os artificiais. Mostra UUID clicável, coordenadas e expiração. |
| `/corpse tp <UUID> <jogador\|x y z>` | Move o corpo para um jogador online ou para as coordenadas na dimensão do comando. |
| `/corpse tp lastdeath <jogador> [destino\|x y z]` | Move o último corpo ativo de morte natural do jogador. Sem destino, move para a posição atual dele. |
| `/corpse remove <UUID>` | Remove um corpo pelo UUID. |
| `/corpse remove player <nick> last` | Remove o corpo ativo mais recente do jogador. |
| `/corpse remove player <nick> all` | Remove todos os corpos ativos do jogador. |
| `/corpse remove all created` | Remove os corpos artificiais de `create` e `spawn`. |
| `/corpse remove all` | Remove todos os corpos registrados. |

Em `create` e `spawn`, `true` libera o saque e `false` bloqueia. A duração padrão é `0` (permanente). O tempo só passa enquanto o corpo está carregado. O saque padrão de `spawn` é `true`.

Sem UUID, `edit`, `loot` e `skin` usam o corpo mais próximo em até 8 blocos. Os comandos de remoção apagam também os itens do corpo.
