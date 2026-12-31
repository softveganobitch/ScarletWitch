package dev.caos.caosmod;

import static dev.caos.caosmod.SpellKit.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/** A lista de feiticos do Darkhold. Os seis primeiros sao especiais (tratados em Grimoire). */
public final class Spells {
    public static final String[] CATEGORIES = {"Destruição", "Proteção", "Mente", "Maldições", "Transformação",
            "Invocação", "Movimento", "Natureza", "Matéria", "Proibidos"};
    private static final int DESTRUICAO = 0, PROTECAO = 1, MENTE = 2, MALDICOES = 3, TRANSFORMACAO = 4,
            INVOCACAO = 5, MOVIMENTO = 6, NATUREZA = 7, MATERIA = 8, PROIBIDOS = 9;

    public static final int ASTRAL = 0, SONHO = 1, CRIATURAS = 2, POMAR = 3, NEVOA = 4, RUINA = 5;

    public record Spell(String id, String name, String about, int category, int cost, int corruption,
                        Effect effect) {}

    public static final List<Spell> ALL = new ArrayList<>();

    private static void add(String id, int category, int cost, int corruption, String name, String about,
                            Effect effect) {
        ALL.add(new Spell(id, name, about, category, cost, corruption, effect));
    }

    private static void special(String id, int category, int cost, String name, String about) {
        ALL.add(new Spell(id, name, about, category, cost, 0, null));
    }

    public static int indexOf(String id) {
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    static {
        special("astral", MOVIMENTO, 30, "Projeção Astral", "Sai do corpo ou estuda o livro.");
        special("sonho", MENTE, 60, "Dreamwalking", "Você passa a ser a criatura que olha.");
        special("criaturas", INVOCACAO, 70, "Criaturas do Abismo", "Três criaturas caçam o alvo.");
        special("pomar", MENTE, 60, "Pomar Ilusório", "Um pomar enorme brota ao redor.");
        special("nevoa", MENTE, 80, "Névoa Escarlate", "Uma névoa gigante que confunde.");
        special("ruina", PROIBIDOS, 150, "Ruína de Wundagore", "Destrói o livro e tudo em volta.");

        // ---------- destruicao ----------
        add("lanca", DESTRUICAO, 20, 2, "Lança do Caos", "Perfura o alvo.", entity((c, t) -> hurt(c, t, 14)));
        add("meteoro", DESTRUICAO, 60, 5, "Meteoro Escarlate", "Uma rocha cai onde você olha.",
                point((c, at) -> later(c, 25, () -> explode(c, at, 4.5F, 24))));
        add("chuva_lancas", DESTRUICAO, 70, 5, "Chuva de Lanças", "Lanças caem sobre a área.",
                point((c, at) -> repeat(c, 60, 6, () -> strike(c, scatter(c, at, 6), 10))));
        add("onda", DESTRUICAO, 35, 3, "Onda de Choque", "Arremessa tudo ao seu redor.",
                self(c -> foes(c, c.p().position(), 8).forEach(t -> {
                    hurt(c, t, 8);
                    push(t, away(c, t).scale(1.6).add(0, 0.5, 0));
                })));
        add("raio", DESTRUICAO, 40, 3, "Raio do Caos", "Um relâmpago atinge o ponto.",
                point((c, at) -> lightning(c, at)));
        add("cadeia", DESTRUICAO, 45, 4, "Corrente de Energia", "Salta entre vários inimigos.",
                entity((c, t) -> foes(c, t.position(), 8).stream().limit(6).forEach(o -> hurt(c, o, 11))));
        add("implosao", DESTRUICAO, 55, 5, "Implosão", "Puxa tudo para o centro e estoura.", point((c, at) -> {
            repeat(c, 20, 2, () -> foes(c, at, 9).forEach(t -> push(t, at.subtract(t.position()).scale(0.14))));
            later(c, 24, () -> explode(c, at, 3F, 18));
        }));
        add("terremoto", DESTRUICAO, 60, 5, "Fúria da Terra", "O chão treme e derruba.",
                self(c -> repeat(c, 60, 10, () -> foes(c, c.p().position(), 10).stream().filter(t -> t.onGround())
                        .forEach(t -> {
                            hurt(c, t, 4);
                            push(t, new net.minecraft.world.phys.Vec3(0, 0.45, 0));
                        }))));
        add("fogo_caos", DESTRUICAO, 35, 3, "Fogo do Caos", "Incendeia os inimigos em volta do ponto.",
                point((c, at) -> foes(c, at, 5).forEach(t -> {
                    t.igniteForSeconds(10);
                    hurt(c, t, 5);
                })));
        add("decapitar", DESTRUICAO, 90, 10, "Sentença", "Termina um alvo já enfraquecido.",
                entity((c, t) -> hurt(c, t, t.getHealth() < t.getMaxHealth() * 0.4F ? 200 : 8)));

        // ---------- protecao ----------
        add("pele_pedra", PROTECAO, 35, 0, "Pele de Pedra", "Muita resistência por 30 s.",
                self(c -> buff(c.p(), MobEffects.DAMAGE_RESISTANCE, 30, 2)));
        add("egide", PROTECAO, 40, 0, "Égide Escarlate", "Corações extras de absorção.",
                self(c -> buff(c.p(), MobEffects.ABSORPTION, 120, 4)));
        add("refletir", PROTECAO, 45, 2, "Espelho de Guerra", "Devolve projéteis por 15 s.",
                self(c -> repeat(c, 300, 1, () -> reflect(c, 4))));
        add("gaiola", PROTECAO, 30, 0, "Cúpula de Vidro", "Uma cúpula temporária em volta.",
                self(c -> shellBlocks(c, c.p().blockPosition(), 3, Blocks.RED_STAINED_GLASS, 300, true)));
        add("repelir", PROTECAO, 40, 1, "Círculo de Repulsão", "Nada hostil chega perto por 20 s.",
                self(c -> repeat(c, 400, 4, () -> foes(c, c.p().position(), 5)
                        .forEach(t -> push(t, away(c, t).scale(0.55).add(0, 0.1, 0))))));
        add("ignifugo", PROTECAO, 25, 0, "Manto Ígneo", "Imune a fogo e lava por 3 min.",
                self(c -> buff(c.p(), MobEffects.FIRE_RESISTANCE, 180, 0)));
        add("curar", PROTECAO, 45, 3, "Refazer a Carne", "Recupera toda a vida.",
                self(c -> c.p().heal(c.p().getMaxHealth())));
        add("purificar", PROTECAO, 30, 0, "Purificação", "Remove efeitos ruins.", self(c -> cleanse(c.p())));
        add("guardiao", PROTECAO, 60, 2, "Guardião de Ferro", "Um golem protege você por 2 min.",
                self(c -> summon(c, EntityType.IRON_GOLEM, 1, 2400)));
        add("aliados_vivos", PROTECAO, 45, 1, "Bênção do Círculo", "Cura e protege quem está perto.",
                self(c -> friends(c, 10).forEach(t -> {
                    buff(t, MobEffects.REGENERATION, 15, 2);
                    buff(t, MobEffects.DAMAGE_RESISTANCE, 15, 1);
                })));

        // ---------- mente ----------
        add("medo", MENTE, 30, 3, "Pavor", "Os inimigos fogem de você.",
                self(c -> repeat(c, 160, 5, () -> mobs(c, c.p().position(), 14).forEach(m -> flee(c, m)))));
        add("sono", MENTE, 40, 2, "Sono Profundo", "Adormece o alvo por 20 s.",
                control((c, t) -> {
                    freeze(c, t, 400);
                    buff(t, MobEffects.DARKNESS, 20, 0);
                }));
        add("esquecimento", MENTE, 25, 2, "Esquecimento", "Eles esquecem que viram você.",
                self(c -> mobs(c, c.p().position(), 24).forEach(m -> {
                    m.setTarget(null);
                    m.setLastHurtByMob(null);
                })));
        add("furia", MENTE, 40, 4, "Discórdia", "Os inimigos atacam uns aos outros.",
                point((c, at) -> repeat(c, 300, 20, () -> brawl(mobs(c, at, 10)))));
        add("pesadelo", MENTE, 35, 4, "Pesadelo", "Escuridão, náusea e fraqueza.",
                entity((c, t) -> {
                    buff(t, MobEffects.DARKNESS, 20, 0);
                    buff(t, MobEffects.CONFUSION, 20, 0);
                    buff(t, MobEffects.WEAKNESS, 20, 1);
                }));
        add("ler_mente", MENTE, 15, 1, "Ler Mentes", "Revela todos os seres em volta.",
                self(c -> mobs(c, c.p().position(), 48).forEach(m -> buff(m, MobEffects.GLOWING, 30, 0))));
        add("paralisia", MENTE, 45, 3, "Prender a Vontade", "Congela todos perto do ponto.",
                point((c, at) -> mobs(c, at, 6).forEach(m -> freeze(c, m, 160))));
        add("devocao", MENTE, 50, 5, "Devoção", "O alvo passa a lutar por você.",
                control((c, t) -> enthrall(c, t, 1200)));
        add("vozes", MENTE, 20, 1, "Sussurros", "Atrai as criaturas para um ponto.",
                point((c, at) -> repeat(c, 100, 10, () -> mobs(c, at, 20).forEach(m -> {
                    m.setTarget(null);
                    m.getNavigation().moveTo(at.x, at.y, at.z, 1.1);
                }))));

        // ---------- maldicoes ----------
        add("apodrecer", MALDICOES, 40, 5, "Apodrecer", "A carne definha aos poucos.",
                entity((c, t) -> buff(t, MobEffects.WITHER, 15, 2)));
        add("veneno", MALDICOES, 30, 3, "Sangue Envenenado", "Envenena o alvo.",
                entity((c, t) -> buff(t, MobEffects.POISON, 20, 2)));
        add("azar", MALDICOES, 25, 2, "Mau Agouro", "Azar e fome.", entity((c, t) -> {
            buff(t, MobEffects.UNLUCK, 60, 2);
            buff(t, MobEffects.HUNGER, 60, 3);
        }));
        add("fraqueza", MALDICOES, 30, 3, "Mãos Vazias", "O alvo quase não causa dano.",
                entity((c, t) -> buff(t, MobEffects.WEAKNESS, 45, 4)));
        add("chumbo", MALDICOES, 30, 3, "Pés de Chumbo", "O alvo mal se arrasta.",
                entity((c, t) -> buff(t, MobEffects.MOVEMENT_SLOWDOWN, 30, 5)));
        add("cegueira", MALDICOES, 30, 3, "Véu Negro", "Cega quem está no local.",
                point((c, at) -> foes(c, at, 6).forEach(t -> buff(t, MobEffects.BLINDNESS, 20, 0))));
        add("marca", MALDICOES, 35, 4, "Marca da Ruína", "Quem você marca explode depois.",
                entity((c, t) -> {
                    buff(t, MobEffects.GLOWING, 5, 0);
                    later(c, 100, () -> explode(c, t.position().add(0, 1, 0), 3F, 22));
                }));
        add("ligacao", MALDICOES, 50, 6, "Laço de Dor", "A dor de um se espalha aos outros.",
                entity((c, t) -> repeat(c, 200, 20, () -> {
                    if (!t.isAlive()) return;
                    foes(c, t.position(), 10).forEach(o -> hurt(c, o, 3));
                })));
        add("dreno", MALDICOES, 40, 6, "Sifão de Vida", "Rouba a vida do alvo.",
                entity((c, t) -> repeat(c, 100, 10, () -> {
                    if (!t.isAlive()) return;
                    hurt(c, t, 3);
                    c.p().heal(2);
                })));
        add("levitar_alvo", MALDICOES, 30, 2, "Sem Chão", "O alvo sobe e depois despenca.",
                control((c, t) -> buff(t, MobEffects.LEVITATION, 5, 3)));

        // ---------- transformacao ----------
        add("virar_sapo", TRANSFORMACAO, 45, 3, "Virar Sapo", "O alvo vira um sapo por 30 s.",
                control((c, t) -> polymorph(c, t, EntityType.FROG, 600)));
        add("virar_ovelha", TRANSFORMACAO, 45, 3, "Virar Ovelha", "O alvo vira uma ovelha.",
                control((c, t) -> polymorph(c, t, EntityType.SHEEP, 600)));
        add("virar_galinha", TRANSFORMACAO, 45, 3, "Virar Galinha", "O alvo vira uma galinha.",
                control((c, t) -> polymorph(c, t, EntityType.CHICKEN, 600)));
        add("virar_coelho", TRANSFORMACAO, 45, 3, "Virar Coelho", "O alvo vira um coelho.",
                control((c, t) -> polymorph(c, t, EntityType.RABBIT, 600)));
        add("encolher", TRANSFORMACAO, 35, 2, "Encolher", "O alvo fica minúsculo.",
                control((c, t) -> attribute(c, t, Attributes.SCALE, -0.6, 600)));
        add("agigantar", TRANSFORMACAO, 35, 2, "Agigantar", "O alvo fica enorme.",
                control((c, t) -> attribute(c, t, Attributes.SCALE, 1.5, 600)));
        add("ser_gigante", TRANSFORMACAO, 50, 4, "Forma Titânica", "Você cresce e fica mais forte.",
                self(c -> {
                    attribute(c, c.p(), Attributes.SCALE, 2.0, 600);
                    attribute(c, c.p(), Attributes.STEP_HEIGHT, 1.5, 600);
                    buff(c.p(), MobEffects.DAMAGE_BOOST, 30, 3);
                }));
        add("ser_pequeno", TRANSFORMACAO, 30, 1, "Forma Diminuta", "Você fica bem pequeno.",
                self(c -> attribute(c, c.p(), Attributes.SCALE, -0.7, 600)));
        add("alcance", TRANSFORMACAO, 30, 1, "Braços do Caos", "Alcança blocos e seres distantes.",
                self(c -> {
                    attribute(c, c.p(), Attributes.BLOCK_INTERACTION_RANGE, 3, 1200);
                    attribute(c, c.p(), Attributes.ENTITY_INTERACTION_RANGE, 3, 1200);
                }));
        add("invisivel", TRANSFORMACAO, 35, 2, "Desaparecer", "Invisível por 45 s.", self(c -> {
            buff(c.p(), MobEffects.INVISIBILITY, 45, 0);
            mobs(c, c.p().position(), 32).forEach(m -> m.setTarget(null));
        }));

        // ---------- invocacao ----------
        add("mortos", INVOCACAO, 55, 6, "Legião dos Mortos", "Zumbis lutam por você.",
                self(c -> summon(c, EntityType.ZOMBIE, 4, 1200)));
        add("arqueiros", INVOCACAO, 60, 6, "Arqueiros de Osso", "Esqueletos atiram por você.",
                self(c -> summon(c, EntityType.SKELETON, 3, 1200)));
        add("matilha", INVOCACAO, 45, 2, "Matilha", "Lobos leais por 2 min.",
                self(c -> summon(c, EntityType.WOLF, 4, 2400)));
        add("espiritos", INVOCACAO, 55, 5, "Espíritos Vingativos", "Vexes atacam os inimigos.",
                self(c -> summon(c, EntityType.VEX, 4, 600)));
        add("enxame", INVOCACAO, 35, 3, "Enxame", "Abelhas furiosas cercam o alvo.",
                entity((c, t) -> swarm(c, t, EntityType.BEE, 6, 500)));
        add("aranhas", INVOCACAO, 40, 4, "Ninhada", "Aranhas surgem sobre o alvo.",
                entity((c, t) -> swarm(c, t, EntityType.CAVE_SPIDER, 4, 600)));
        add("neve", INVOCACAO, 30, 0, "Sentinelas de Neve", "Três bonecos de neve.",
                self(c -> summon(c, EntityType.SNOW_GOLEM, 3, 1800)));
        add("companhia", INVOCACAO, 25, 0, "Pequeno Ajudante", "Um allay para buscar itens.",
                self(c -> summon(c, EntityType.ALLAY, 1, 6000)));
        add("familiar", INVOCACAO, 25, 0, "Coelho de Agatha", "Senhor Coelhinho veio ficar.",
                self(c -> named(summon(c, EntityType.RABBIT, 1, 6000), "Señor Scratchy")));

        // ---------- movimento ----------
        add("teleporte", MOVIMENTO, 30, 2, "Passo do Caos", "Teleporta até onde olha.",
                point((c, at) -> blink(c, at)));
        add("trocar", MOVIMENTO, 35, 3, "Troca de Lugar", "Troca de posição com o alvo.",
                control((c, t) -> swap(c, t)));
        add("puxar", MOVIMENTO, 20, 1, "Vem Cá", "Puxa o alvo até você.",
                entity((c, t) -> push(t, c.p().position().subtract(t.position()).scale(0.22).add(0, 0.4, 0))));
        add("salto", MOVIMENTO, 25, 0, "Salto Impossível", "Dispara para a frente.", self(c -> {
            push(c.p(), c.p().getLookAngle().scale(2.8).add(0, 0.4, 0));
            buff(c.p(), MobEffects.SLOW_FALLING, 12, 0);
        }));
        add("celeridade", MOVIMENTO, 25, 0, "Celeridade", "Corre e pula muito.", self(c -> {
            buff(c.p(), MobEffects.MOVEMENT_SPEED, 60, 3);
            buff(c.p(), MobEffects.JUMP, 60, 2);
        }));
        add("pluma", MOVIMENTO, 15, 0, "Queda Suave", "Nunca cai rápido por 3 min.",
                self(c -> buff(c.p(), MobEffects.SLOW_FALLING, 180, 0)));
        add("marcar", MOVIMENTO, 10, 0, "Marcar o Lugar", "Guarda este ponto.", self(c -> mark(c)));
        add("voltar", MOVIMENTO, 40, 2, "Retornar à Marca", "Volta ao ponto marcado.", self(c -> recall(c)));
        add("lar", MOVIMENTO, 60, 3, "Porta para Casa", "Vai à sua cama, até de outra dimensão.",
                self(c -> home(c)));

        // ---------- natureza ----------
        add("tempestade", NATUREZA, 50, 4, "Tempestade", "Chuva e trovões no mundo.",
                self(c -> weather(c, true)));
        add("ceu_limpo", NATUREZA, 30, 0, "Céu Limpo", "Acaba com a chuva.", self(c -> weather(c, false)));
        add("noite", NATUREZA, 60, 6, "Anoitecer", "O mundo vira noite.", self(c -> time(c, 14000)));
        add("alvorada", NATUREZA, 60, 0, "Alvorada", "O mundo vira dia.", self(c -> time(c, 1000)));
        add("florescer", NATUREZA, 35, 0, "Florescer", "Plantas crescem de uma vez.",
                self(c -> grow(c, 8)));
        add("jardim", NATUREZA, 30, 0, "Jardim Súbito", "Flores brotam no chão.",
                point((c, at) -> flowers(c, at, 6)));
        add("vinhas", NATUREZA, 35, 2, "Raízes Vivas", "Teias prendem quem está no ponto.",
                point((c, at) -> foes(c, at, 5)
                        .forEach(t -> place(c, t.blockPosition(), Blocks.COBWEB, 200))));
        add("nevasca", NATUREZA, 45, 3, "Nevasca", "Congela a área.",
                point((c, at) -> repeat(c, 120, 10, () -> foes(c, at, 7).forEach(t -> {
                    t.setTicksFrozen(t.getTicksRequiredToFreeze() + 60);
                    hurt(c, t, 2);
                    buff(t, MobEffects.MOVEMENT_SLOWDOWN, 3, 2);
                }))));
        add("apagar", NATUREZA, 15, 0, "Extinguir", "Apaga fogo em volta.", self(c -> extinguish(c, 12)));
        add("respirar", NATUREZA, 25, 0, "Dom das Águas", "Respira e nada bem por 5 min.", self(c -> {
            buff(c.p(), MobEffects.WATER_BREATHING, 300, 0);
            buff(c.p(), MobEffects.DOLPHINS_GRACE, 300, 0);
        }));

        // ---------- materia ----------
        add("ponte", MATERIA, 25, 0, "Ponte Escarlate", "Cria uma ponte à frente.",
                self(c -> bridge(c, 24, 600)));
        add("muralha", MATERIA, 35, 0, "Muralha", "Ergue uma parede onde olha.",
                point((c, at) -> wall(c, at, 9, 5, 600)));
        add("escada", MATERIA, 25, 0, "Escada Suspensa", "Degraus surgem no ar.",
                self(c -> stairs(c, 16, 600)));
        add("prisao", MATERIA, 45, 4, "Prisão de Obsidiana", "Encerra o alvo por 20 s.",
                control((c, t) -> shellBlocks(c, t.blockPosition(), 2, Blocks.OBSIDIAN, 400, false)));
        add("demolir", MATERIA, 55, 3, "Desfazer a Matéria", "Abre um buraco sem deixar entulho.",
                point((c, at) -> dig(c, at, 3, false)));
        add("colher", MATERIA, 40, 1, "Colheita Arcana", "Quebra os blocos e solta os itens.",
                point((c, at) -> dig(c, at, 2, true)));
        add("fundir", MATERIA, 30, 1, "Forja do Caos", "Funde os minérios que você carrega.",
                self(c -> smelt(c)));
        add("reparar", MATERIA, 40, 2, "Reparar", "Conserta o item na mão.", self(c -> repair(c)));
        add("luz", MATERIA, 15, 0, "Orbes de Luz", "Ilumina ao redor por 5 min.",
                self(c -> lights(c, 12, 6000)));
        add("atrair_itens", MATERIA, 10, 0, "Imã Arcano", "Traz os itens caídos.",
                self(c -> magnet(c, 24)));

        // ---------- proibidos ----------
        add("parar_tempo", PROIBIDOS, 130, 15, "Parar o Tempo", "Tudo congela por 8 s.",
                self(c -> stopTime(c, 24, 160)));
        add("aniquilar", PROIBIDOS, 140, 20, "Aniquilação", "Desfaz os inimigos em pó.",
                self(c -> foes(c, c.p().position(), 12).forEach(t -> dust(c, t))));
        add("singularidade", PROIBIDOS, 130, 15, "Singularidade", "Um vórtice engole tudo.", point((c, at) -> {
            repeat(c, 100, 2, () -> foes(c, at, 14).forEach(t -> {
                push(t, at.subtract(t.position()).normalize().scale(0.3));
                if (t.position().distanceTo(at) < 2.5) hurt(c, t, 4);
            }));
            later(c, 104, () -> explode(c, at, 5F, 30));
        }));
        add("ascensao", PROIBIDOS, 120, 12, "Ascensão", "Você se torna quase invencível.", self(c -> {
            buff(c.p(), MobEffects.DAMAGE_BOOST, 45, 4);
            buff(c.p(), MobEffects.DAMAGE_RESISTANCE, 45, 3);
            buff(c.p(), MobEffects.REGENERATION, 45, 3);
            buff(c.p(), MobEffects.MOVEMENT_SPEED, 45, 2);
        }));
        add("sacrificio", PROIBIDOS, 0, 15, "Pacto de Sangue", "Troca vida por energia.", self(c -> sacrifice(c)));
        add("apocalipse", PROIBIDOS, 150, 25, "Apocalipse", "O céu desaba ao seu redor.",
                self(c -> repeat(c, 120, 4, () -> {
                    var at = scatter(c, c.p().position(), 18);
                    if (at.distanceTo(c.p().position()) > 5) {
                        impact(c, "apocalipse", at);
                        later(c, 6, () -> explode(c, at, 3F, 16));
                    }
                })));
        add("ceifar", PROIBIDOS, 100, 15, "Ceifar Almas", "Fere todos e cura você.",
                self(c -> foes(c, c.p().position(), 16).forEach(t -> {
                    hurt(c, t, 20);
                    c.p().heal(3);
                })));
        add("exercito", PROIBIDOS, 140, 18, "Exército da Feiticeira", "Uma horda responde ao chamado.",
                self(c -> {
                    summon(c, EntityType.ZOMBIE, 5, 900);
                    summon(c, EntityType.SKELETON, 4, 900);
                    summon(c, EntityType.VEX, 3, 900);
                }));
        add("sem_mais_mutantes", PROIBIDOS, 150, 25, "Nunca Mais", "Apaga todos os hostis próximos.",
                self(c -> mobs(c, c.p().position(), 40).stream()
                        .filter(m -> m instanceof net.minecraft.world.entity.monster.Enemy)
                        .forEach(m -> vanish(c, m))));
    }
}
