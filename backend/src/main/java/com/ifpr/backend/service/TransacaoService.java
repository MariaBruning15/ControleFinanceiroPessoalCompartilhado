package com.ifpr.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.backend.dto.DashboardSummaryDTO;
import com.ifpr.backend.exception.ResourceNotFoundException;
import com.ifpr.backend.model.Carteira;
import com.ifpr.backend.model.Categoria;
import com.ifpr.backend.model.Transacao;
import com.ifpr.backend.model.Usuario;
import com.ifpr.backend.model.enums.PapelCarteira;
import com.ifpr.backend.model.enums.TipoTransacao;
import com.ifpr.backend.repository.CarteiraRepository;
import com.ifpr.backend.repository.CategoriaRepository;
import com.ifpr.backend.repository.TransacaoRepository;
import com.ifpr.backend.repository.UsuarioRepository;

@Service
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final CarteiraRepository carteiraRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final CarteiraService carteiraService;
    private final CarteiraEventosService eventosService;

    public TransacaoService(TransacaoRepository transacaoRepository,
                            CarteiraRepository carteiraRepository,
                            CategoriaRepository categoriaRepository,
                            UsuarioRepository usuarioRepository,
                            CarteiraService carteiraService,
                            CarteiraEventosService eventosService) {
        this.transacaoRepository = transacaoRepository;
        this.carteiraRepository = carteiraRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.carteiraService = carteiraService;
        this.eventosService = eventosService;
    }

    public Page<Transacao> listarPorCarteiraEFiltros(UUID carteiraId, UUID usuarioId, TipoTransacao tipo,
                                                     UUID categoryId, LocalDate startDate, LocalDate endDate,
                                                     Pageable pageable) {
        carteiraService.validarMembro(carteiraId, usuarioId);
        return transacaoRepository.findComFiltrosEPaginacao(carteiraId, tipo, categoryId, startDate, endDate, pageable);
    }

    public Transacao detalharTransacao(UUID carteiraId, UUID transacaoId, UUID usuarioId) {
        carteiraService.validarMembro(carteiraId, usuarioId);
        return transacaoRepository.findByIdAndCarteiraId(transacaoId, carteiraId)
                .orElseThrow(() -> new ResourceNotFoundException("Transação não encontrada nesta carteira."));
    }

    @Transactional
    public Transacao criarTransacao(UUID carteiraId, UUID categoryId, UUID usuarioId, Transacao transacao) {
        carteiraService.validarPermissao(carteiraId, usuarioId, List.of(PapelCarteira.DONO, PapelCarteira.EDITOR));

        Carteira carteira = carteiraRepository.findById(carteiraId)
                .orElseThrow(() -> new ResourceNotFoundException("Carteira não encontrada."));

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        if (categoryId != null) {
            transacao.setCategoria(buscarCategoriaPermitida(categoryId, carteiraId, usuarioId));
        }

        transacao.setCarteira(carteira);
        transacao.setCriadoPor(usuario);

        Transacao salva = transacaoRepository.save(transacao);
        eventosService.publicarTransacao(carteiraId, "CRIADA", salva, usuarioId);
        return salva;
    }

    @Transactional
    public Transacao atualizarTransacao(UUID carteiraId, UUID transacaoId, UUID categoryId, UUID usuarioId, Transacao dados) {
        carteiraService.validarPermissao(carteiraId, usuarioId, List.of(PapelCarteira.DONO, PapelCarteira.EDITOR));

        Transacao transacao = transacaoRepository.findByIdAndCarteiraId(transacaoId, carteiraId)
                .orElseThrow(() -> new ResourceNotFoundException("Transação não encontrada nesta carteira."));

        if (categoryId != null) {
            transacao.setCategoria(buscarCategoriaPermitida(categoryId, carteiraId, usuarioId));
        } else {
            transacao.setCategoria(null);
        }

        transacao.setTipo(dados.getTipo());
        transacao.setValor(dados.getValor());
        transacao.setDescricao(dados.getDescricao());
        transacao.setData(dados.getData());

        Transacao atualizada = transacaoRepository.save(transacao);
        eventosService.publicarTransacao(carteiraId, "ATUALIZADA", atualizada, usuarioId);
        return atualizada;
    }

    @Transactional
    public void removerTransacao(UUID carteiraId, UUID transacaoId, UUID usuarioId) {
        carteiraService.validarPermissao(carteiraId, usuarioId, List.of(PapelCarteira.DONO, PapelCarteira.EDITOR));

        Transacao transacao = transacaoRepository.findByIdAndCarteiraId(transacaoId, carteiraId)
                .orElseThrow(() -> new ResourceNotFoundException("Transação não encontrada nesta carteira."));

        transacaoRepository.delete(transacao);
        eventosService.publicarTransacao(carteiraId, "REMOVIDA", transacao, usuarioId);
    }

    public DashboardSummaryDTO obterResumoDashboard(UUID carteiraId, UUID usuarioId, LocalDate startDate, LocalDate endDate) {
        // Valida se o usuário é membro da carteira
        carteiraService.validarMembro(carteiraId, usuarioId);

        List<Transacao> transacoes = transacaoRepository.findTransacoesParaSummary(carteiraId, startDate, endDate);

        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpense = BigDecimal.ZERO;

        Map<String, BigDecimal[]> monthlyMap = new TreeMap<>(); // "YYYY-MM" -> [income, expense]

        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("yyyy-MM");

        for (Transacao t : transacoes) {
            BigDecimal valor = t.getValor() != null ? t.getValor() : BigDecimal.ZERO;
            String monthKey = t.getData().format(monthFormatter);

            monthlyMap.putIfAbsent(monthKey, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});

            if (t.getTipo() == TipoTransacao.RECEITA) {
                totalIncome = totalIncome.add(valor);
                monthlyMap.get(monthKey)[0] = monthlyMap.get(monthKey)[0].add(valor);
            } else if (t.getTipo() == TipoTransacao.DESPESA) {
                totalExpense = totalExpense.add(valor);
                monthlyMap.get(monthKey)[1] = monthlyMap.get(monthKey)[1].add(valor);
            }
        }

        BigDecimal balance = totalIncome.subtract(totalExpense);
        long transactionCount = transacoes.size();

        // Obtém o resumo agrupado por categoria
        List<DashboardSummaryDTO.CategorySummaryDTO> byCategory = 
                transacaoRepository.findSummaryByCategory(carteiraId, startDate, endDate);

        // Converte o mapa mensal em lista de DTOs
        List<DashboardSummaryDTO.MonthlySummaryDTO> byMonth = monthlyMap.entrySet().stream()
                .map(entry -> new DashboardSummaryDTO.MonthlySummaryDTO(
                        entry.getKey(),
                        entry.getValue()[0],
                        entry.getValue()[1]))
                .collect(Collectors.toList());

        return new DashboardSummaryDTO(totalIncome, totalExpense, balance, transactionCount, byCategory, byMonth);
    }

    /**
     * Uma transação só pode usar categoria padrão do sistema ou categoria criada por um membro
     * da própria carteira. Impede referenciar categorias de estranhos pelo UUID (IDOR).
     */
    private Categoria buscarCategoriaPermitida(UUID categoriaId, UUID carteiraId, UUID usuarioId) {
        Categoria categoria = categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada."));

        if (categoria.getUsuario() != null) {
            UUID donoId = categoria.getUsuario().getId();
            boolean permitida = donoId.equals(usuarioId) || carteiraService.ehMembro(carteiraId, donoId);
            if (!permitida) {
                throw new ResourceNotFoundException("Categoria não encontrada.");
            }
        }
        return categoria;
    }
}
