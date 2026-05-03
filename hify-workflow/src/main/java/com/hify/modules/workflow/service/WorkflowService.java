package com.hify.modules.workflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.modules.workflow.dto.WorkflowResp;
import com.hify.modules.workflow.dto.WorkflowResp.EdgeDto;
import com.hify.modules.workflow.dto.WorkflowResp.NodeDto;
import com.hify.modules.workflow.entity.WorkflowEdgePo;
import com.hify.modules.workflow.entity.WorkflowNodePo;
import com.hify.modules.workflow.entity.WorkflowPo;
import com.hify.modules.workflow.mapper.WorkflowEdgeMapper;
import com.hify.modules.workflow.mapper.WorkflowMapper;
import com.hify.modules.workflow.mapper.WorkflowNodeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkflowService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final WorkflowMapper wfMapper;
    private final WorkflowNodeMapper nodeMapper;
    private final WorkflowEdgeMapper edgeMapper;

    public IPage<WorkflowPo> list(int page, int size) {
        return wfMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<WorkflowPo>().orderByDesc(WorkflowPo::getCreatedAt));
    }

    public void publish(Long id) {
        WorkflowPo po = wfMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "工作流不存在");
        po.setStatus("published");
        wfMapper.updateById(po);
    }

    public WorkflowResp getById(Long id) {
        WorkflowPo wf = wfMapper.selectById(id);
        if (wf == null) throw new BizException(ErrorCode.NOT_FOUND, "工作流不存在");
        return toResp(wf);
    }

    @Transactional
    public WorkflowResp create(WorkflowPo po, List<NodeDto> nodes, List<EdgeDto> edges) {
        if (po.getStatus() == null) po.setStatus("draft");
        wfMapper.insert(po);

        insertNodes(po.getId(), nodes);
        insertEdges(po.getId(), edges);

        return toResp(po);
    }

    @Transactional
    public WorkflowResp update(Long id, WorkflowPo po, List<NodeDto> nodes, List<EdgeDto> edges) {
        WorkflowPo existing = wfMapper.selectById(id);
        if (existing == null) throw new BizException(ErrorCode.NOT_FOUND, "工作流不存在");

        if (po.getName() != null) existing.setName(po.getName());
        if (po.getDescription() != null) existing.setDescription(po.getDescription());
        if (po.getStatus() != null) existing.setStatus(po.getStatus());
        wfMapper.updateById(existing);

        // 旧节点和连线物理删除，再插入新的（避免唯一索引冲突）
        nodeMapper.physicalDeleteByWorkflowId(id);
        edgeMapper.physicalDeleteByWorkflowId(id);

        insertNodes(id, nodes);
        insertEdges(id, edges);

        return toResp(existing);
    }

    @Transactional
    public void delete(Long id) {
        WorkflowPo wf = wfMapper.selectById(id);
        if (wf == null) throw new BizException(ErrorCode.NOT_FOUND, "工作流不存在");
        wfMapper.deleteById(id);
        nodeMapper.physicalDeleteByWorkflowId(id);
        edgeMapper.physicalDeleteByWorkflowId(id);
    }

    // ---- internal ----

    private void insertNodes(Long wfId, List<NodeDto> nodes) {
        if (nodes == null) return;
        for (NodeDto n : nodes) {
            WorkflowNodePo po = new WorkflowNodePo();
            po.setWorkflowId(wfId);
            po.setNodeId(n.getNodeId());
            po.setType(n.getType());
            po.setLabel(n.getLabel());
            po.setPositionX(n.getPositionX());
            po.setPositionY(n.getPositionY());
            po.setConfigJson(n.getConfigJson());
            nodeMapper.insert(po);
        }
    }

    private void insertEdges(Long wfId, List<EdgeDto> edges) {
        if (edges == null) return;
        for (EdgeDto e : edges) {
            WorkflowEdgePo po = new WorkflowEdgePo();
            po.setWorkflowId(wfId);
            po.setEdgeId(e.getEdgeId());
            po.setSourceNode(e.getSourceNode());
            po.setTargetNode(e.getTargetNode());
            po.setCondition(e.getCondition());
            po.setLabel(e.getLabel());
            edgeMapper.insert(po);
        }
    }

    private WorkflowResp toResp(WorkflowPo wf) {
        WorkflowResp resp = new WorkflowResp();
        resp.setId(wf.getId());
        resp.setName(wf.getName());
        resp.setDescription(wf.getDescription());
        resp.setStatus(wf.getStatus());
        resp.setCreatedAt(wf.getCreatedAt());
        resp.setUpdatedAt(wf.getUpdatedAt());

        List<WorkflowNodePo> nodePos = nodeMapper.selectList(
                new LambdaQueryWrapper<WorkflowNodePo>().eq(WorkflowNodePo::getWorkflowId, wf.getId()));
        resp.setNodes(nodePos.stream().map(n -> {
            NodeDto d = new NodeDto();
            d.setNodeId(n.getNodeId());
            d.setType(n.getType());
            d.setLabel(n.getLabel());
            d.setPositionX(n.getPositionX());
            d.setPositionY(n.getPositionY());
            d.setConfigJson(n.getConfigJson());
            return d;
        }).collect(Collectors.toList()));

        List<WorkflowEdgePo> edgePos = edgeMapper.selectList(
                new LambdaQueryWrapper<WorkflowEdgePo>().eq(WorkflowEdgePo::getWorkflowId, wf.getId()));
        resp.setEdges(edgePos.stream().map(e -> {
            EdgeDto d = new EdgeDto();
            d.setEdgeId(e.getEdgeId());
            d.setSourceNode(e.getSourceNode());
            d.setTargetNode(e.getTargetNode());
            d.setCondition(e.getCondition());
            d.setLabel(e.getLabel());
            return d;
        }).collect(Collectors.toList()));

        return resp;
    }
}
