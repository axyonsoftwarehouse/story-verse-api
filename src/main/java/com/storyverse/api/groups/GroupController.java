package com.storyverse.api.groups;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.storyverse.api.auth.AuthException;
import com.storyverse.api.auth.AuthTokens;

import jakarta.servlet.http.HttpServletRequest;

/** Grupos com chat. Todas as rotas exigem conta e a feature {@code groups}. */
@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {

	private final GroupService service;

	public GroupController(GroupService service) {
		this.service = service;
	}

	@GetMapping
	public List<Map<String, Object>> list(
			@RequestParam(required = false, defaultValue = "mine") String scope,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String book,
			@RequestParam(required = false) Integer limit,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		String token = AuthTokens.bearer(authorization);
		return "public".equals(scope) ? service.publicGroups(token, q, book, limit) : service.myGroups(token);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> create(
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.create(AuthTokens.bearer(authorization), body);
	}

	/** Eventos de todos os grupos da conta (mensagem, apagada, reação, membros). */
	@GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter stream(@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.connect(AuthTokens.bearer(authorization));
	}

	@PostMapping("/join/{code}")
	public Map<String, Object> joinByInvite(
			@PathVariable String code,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.joinByInvite(AuthTokens.bearer(authorization), code);
	}

	@GetMapping("/{id}")
	public Map<String, Object> group(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.group(AuthTokens.bearer(authorization), id);
	}

	@PatchMapping("/{id}")
	public Map<String, Object> update(
			@PathVariable UUID id,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.update(AuthTokens.bearer(authorization), id, body);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.delete(AuthTokens.bearer(authorization), id);
	}

	@PostMapping("/{id}/join")
	public Map<String, Object> join(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.join(AuthTokens.bearer(authorization), id);
	}

	@PostMapping("/{id}/leave")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void leave(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.leave(AuthTokens.bearer(authorization), id);
	}

	@PostMapping("/{id}/invite/rotate")
	public Map<String, Object> rotateInvite(
			@PathVariable UUID id,
			@RequestBody(required = false) Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.rotateInvite(AuthTokens.bearer(authorization), id, body);
	}

	@PostMapping("/{id}/mute")
	public Map<String, Object> mute(
			@PathVariable UUID id,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.setMuted(AuthTokens.bearer(authorization), id, body);
	}

	@PostMapping("/{id}/read")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void read(
			@PathVariable UUID id,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.markRead(AuthTokens.bearer(authorization), id, body);
	}

	@PostMapping("/{id}/typing")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void typing(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.typing(AuthTokens.bearer(authorization), id);
	}

	/** Convites que a conta recebeu e ainda não respondeu. */
	@GetMapping("/invites")
	public List<Map<String, Object>> myInvites(@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.myInvites(AuthTokens.bearer(authorization));
	}

	@PostMapping("/invites/{id}/accept")
	public Map<String, Object> acceptInvite(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.acceptInvite(AuthTokens.bearer(authorization), id);
	}

	@DeleteMapping("/invites/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void declineInvite(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.declineInvite(AuthTokens.bearer(authorization), id);
	}

	/** Busca de convite fechada: sempre lista vazia. */
	@GetMapping("/{id}/invite-candidates")
	public List<Map<String, Object>> inviteCandidates(
			@PathVariable UUID id,
			@RequestParam(required = false) String q,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.inviteCandidates(AuthTokens.bearer(authorization), id, q);
	}

	@GetMapping("/{id}/invites")
	public List<Map<String, Object>> groupInvites(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.groupInvites(AuthTokens.bearer(authorization), id);
	}

	@PostMapping("/{id}/invites")
	public List<Map<String, Object>> invite(
			@PathVariable UUID id,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.invite(AuthTokens.bearer(authorization), id, body);
	}

	@DeleteMapping("/{id}/invites/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancelInvite(
			@PathVariable UUID id,
			@PathVariable UUID userId,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.cancelInvite(AuthTokens.bearer(authorization), id, userId);
	}

	/** Versão antiga do site. Recusada: não dá para achar uma conta pelo e-mail. */
	@PostMapping("/{id}/members")
	public Map<String, Object> addMember(
			@PathVariable UUID id,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.addByEmail(AuthTokens.bearer(authorization), id, body);
	}

	/** Roleplay: encerra e transforma a história em livro (só o dono). */
	@PostMapping("/{id}/book")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public Map<String, Object> startBook(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.startBook(AuthTokens.bearer(authorization), id);
	}

	/** Roleplay: o livro (status e texto) para os membros. */
	@GetMapping("/{id}/book")
	public Map<String, Object> book(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.book(AuthTokens.bearer(authorization), id);
	}

	/** Roleplay: chama o narrador agora. */
	@PostMapping("/{id}/narrate")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void narrate(
			@PathVariable UUID id,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.narrate(AuthTokens.bearer(authorization), id);
	}

	/** Roleplay: o personagem que a pessoa interpreta. */
	@PutMapping("/{id}/character")
	public Map<String, Object> character(
			@PathVariable UUID id,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.setCharacter(AuthTokens.bearer(authorization), id, body);
	}

	/** O aparelho recebeu as mensagens até lastId (selo de recebido). */
	@PostMapping("/{id}/delivered")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delivered(
			@PathVariable UUID id,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.markDelivered(AuthTokens.bearer(authorization), id, body);
	}

	@DeleteMapping("/{id}/members/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removeMember(
			@PathVariable UUID id,
			@PathVariable UUID userId,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.removeMember(AuthTokens.bearer(authorization), id, userId);
	}

	@PatchMapping("/{id}/members/{userId}")
	public Map<String, Object> setRole(
			@PathVariable UUID id,
			@PathVariable UUID userId,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.setRole(AuthTokens.bearer(authorization), id, userId, body);
	}

	@GetMapping("/{id}/messages")
	public List<Map<String, Object>> messages(
			@PathVariable UUID id,
			@RequestParam(required = false) Long before,
			@RequestParam(required = false) Long after,
			@RequestParam(required = false) Integer limit,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.messages(AuthTokens.bearer(authorization), id, before, after, limit);
	}

	@PostMapping("/{id}/messages")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> send(
			@PathVariable UUID id,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.send(AuthTokens.bearer(authorization), id, body);
	}

	/** Foto ou áudio: o arquivo no corpo (Content-Type do arquivo) e os dados na URL. */
	@PostMapping("/{id}/media")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> sendMedia(
			@PathVariable UUID id,
			@RequestParam String kind,
			@RequestParam Map<String, String> params,
			@RequestHeader(value = "Content-Type", required = false) String contentType,
			HttpServletRequest request,
			@RequestHeader(value = "Authorization", required = false) String authorization) throws IOException {
		return service.sendMedia(AuthTokens.bearer(authorization), id, kind, contentType, request.getInputStream(), params);
	}

	/** O arquivo de uma foto/áudio, só para membros. 404 depois que venceu. */
	@GetMapping("/media/{messageId}")
	public ResponseEntity<Resource> media(
			@PathVariable long messageId,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		var file = service.mediaFile(AuthTokens.bearer(authorization), messageId)
				.orElseThrow(() -> new AuthException(404, "Esta mídia já expirou."));
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(file.getValue()))
				// O arquivo nunca muda: o celular guarda e não baixa de novo.
				.cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePrivate().immutable())
				.header("X-Content-Type-Options", "nosniff")
				.body(new FileSystemResource(file.getKey()));
	}

	/** Roleplay: quem escreveu corrige o texto da própria mensagem. */
	@PatchMapping("/messages/{messageId}")
	public Map<String, Object> editMessage(
			@PathVariable long messageId,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.editMessage(AuthTokens.bearer(authorization), messageId, body);
	}

	@DeleteMapping("/messages/{messageId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteMessage(
			@PathVariable long messageId,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		service.deleteMessage(AuthTokens.bearer(authorization), messageId);
	}

	@PutMapping("/messages/{messageId}/reactions")
	public List<Map<String, Object>> react(
			@PathVariable long messageId,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.react(AuthTokens.bearer(authorization), messageId, (String) body.get("emoji"), true);
	}

	@DeleteMapping("/messages/{messageId}/reactions")
	public List<Map<String, Object>> unreact(
			@PathVariable long messageId,
			@RequestParam String emoji,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.react(AuthTokens.bearer(authorization), messageId, emoji, false);
	}

	@PostMapping("/messages/{messageId}/report")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> report(
			@PathVariable long messageId,
			@RequestBody Map<String, Object> body,
			@RequestHeader(value = "Authorization", required = false) String authorization) {
		return service.report(AuthTokens.bearer(authorization), messageId, body);
	}
}
